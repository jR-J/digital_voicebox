# VoiceBox API (FastAPI)

Standalone backend for the Digital VoiceBox project.

## Features
- FastAPI + Pydantic schemas
- Swagger UI at `/docs` (OpenAPI at `/openapi.json`)
- SQLite persistence (`voicebox.db` in backend working directory by default)
- CORS enabled for local frontend development
- Demo auth endpoint for admin/dean roles

## Setup

```bash
cd backend
python -m venv .venv
# Windows PowerShell:
.venv\Scripts\Activate.ps1
pip install -r requirements.txt
```

## Run

```bash
cd backend
uvicorn app.main:app --reload --port 8000
```

API will be available at:
- API: http://localhost:8000
- Swagger UI: http://localhost:8000/docs

## Environment variables (optional)

- `VOICEBOX_DB_PATH` - path to SQLite DB file (default: `voicebox.db` in backend working dir)
- `VOICEBOX_CORS_ORIGINS` - comma-separated origins (default: `http://localhost:5500,http://127.0.0.1:5500,http://localhost:3000,http://127.0.0.1:3000`)
- `VOICEBOX_SUPER_ADMIN_PASSWORD` - demo super admin password (default: `admin123`)
- `VOICEBOX_DEAN_PASSWORD` - demo dean password (default: `dean123`)

## Notes
- This is a demo/learning backend. Auth is intentionally simple and not production-ready.
- Student submissions are treated as anonymous by the system, but free-text content may identify the author.
