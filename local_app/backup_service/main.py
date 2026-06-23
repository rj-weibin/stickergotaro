import os
import json
import shutil
from datetime import datetime
from pathlib import Path
from typing import Optional

from fastapi import FastAPI, UploadFile, File, Form, HTTPException
from fastapi.responses import JSONResponse, FileResponse
from fastapi.staticfiles import StaticFiles

app = FastAPI(title="StickerGo Backup Service", version="1.0.0")

BACKUP_DIR = Path(os.getenv("BACKUP_DIR", "/data/backups"))
PHOTOS_DIR = BACKUP_DIR / "photos"
DB_DIR = BACKUP_DIR / "db"

BACKUP_DIR.mkdir(parents=True, exist_ok=True)
PHOTOS_DIR.mkdir(parents=True, exist_ok=True)
DB_DIR.mkdir(parents=True, exist_ok=True)

# Mount photos directory to serve files
app.mount("/photos", StaticFiles(directory=str(PHOTOS_DIR)), name="photos")


@app.get("/api/sync/status")
async def health_check():
    current_file = DB_DIR / "current.json"
    last_backup_time = None
    backup_version = 0
    records_count = 0
    
    photos_count = len([p for p in PHOTOS_DIR.glob("*") if p.is_file()]) if PHOTOS_DIR.exists() else 0
    
    if current_file.exists():
        try:
            with open(current_file, "r", encoding="utf-8") as f:
                data = json.load(f)
            last_backup_time = data.get("syncTimestamp")
            backup_version = data.get("version", 0)
            records_count = len(data.get("records", []))
        except Exception:
            pass

    return {
        "status": "ok",
        "service": "stickergo-backup",
        "backup_dir": str(BACKUP_DIR),
        "timestamp": datetime.now().isoformat(),
        "last_backup_time": last_backup_time,
        "backup_version": backup_version,
        "records_count": records_count,
        "photos_count": photos_count
    }


@app.post("/api/sync/data")
async def sync_data(payload: str = Form(...)):
    """Receive full database export as JSON."""
    try:
        data = json.loads(payload)
    except json.JSONDecodeError:
        raise HTTPException(status_code=400, detail="Invalid JSON payload")

    timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")

    # Save current backup
    current_file = DB_DIR / "current.json"
    # Archive previous if exists
    if current_file.exists():
        archive_dir = DB_DIR / "archive"
        archive_dir.mkdir(exist_ok=True)
        archive_file = archive_dir / f"backup_{timestamp}.json"
        shutil.copy2(current_file, archive_file)
        # Keep only last 10 archives
        archives = sorted(archive_dir.glob("backup_*.json"))
        for old in archives[:-10]:
            old.unlink()

    with open(current_file, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)

    record_count = len(data.get("records", []))
    wish_count = len(data.get("wishes", []))
    task_count = len(data.get("tasks", []))
    log_count = len(data.get("logs", []))

    return {
        "status": "success",
        "timestamp": timestamp,
        "synced": {
            "records": record_count,
            "wishes": wish_count,
            "tasks": task_count,
            "logs": log_count
        }
    }


@app.post("/api/sync/photo")
async def sync_photo(
    filename: str = Form(...),
    file: UploadFile = File(...)
):
    """Receive a single photo file."""
    safe_filename = Path(filename).name  # prevent path traversal
    if not safe_filename:
        raise HTTPException(status_code=400, detail="Invalid filename")

    dest = PHOTOS_DIR / safe_filename
    with open(dest, "wb") as f:
        content = await file.read()
        f.write(content)

    return {"status": "success", "filename": safe_filename, "size": len(content)}


@app.get("/api/sync/backup")
async def get_backup():
    """Return the current backup data."""
    current_file = DB_DIR / "current.json"
    if not current_file.exists():
        return {"status": "empty", "data": None}

    with open(current_file, "r", encoding="utf-8") as f:
        data = json.load(f)

    return {"status": "ok", "data": data}


@app.get("/api/sync/photos")
async def list_photos():
    """List all backed-up photo filenames."""
    photos = [p.name for p in PHOTOS_DIR.glob("*") if p.is_file()]
    return {"status": "ok", "count": len(photos), "photos": photos}
