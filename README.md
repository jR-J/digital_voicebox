# Digital VoiceBox

This project is being split into two standalone parts (recommended for independent development/deployment):

- `backend/` — **FastAPI** standalone API (Python, Pydantic schemas, Swagger UI, SQLite)
- `frontend/` — **Standalone web frontend** (plain HTML/CSS/JS) that calls the API over HTTP (CORS)

The original Java Swing desktop implementation is still present in `src/` for reference.

## Project structure

```text
digital_voicebox/
├── backend/                  # Standalone FastAPI backend
│   ├── app/
│   │   ├── main.py           # FastAPI app + routes + CORS
│   │   ├── schemas.py        # Pydantic models/enums (API schema)
│   │   ├── services.py       # Business logic / DB operations
│   │   ├── db.py             # SQLite connection + schema init
│   │   └── config.py         # Env-based settings
│   ├── requirements.txt
│   └── README.md
├── frontend/                 # Standalone frontend (HTML/CSS/JS)
│   ├── index.html
│   ├── styles.css
│   ├── app.js                # API client (configure API_BASE_URL)
│   └── README.md
├── src/                      # Legacy Java Swing app (original implementation)
├── pom.xml                   # Legacy Java/Maven build
└── README.md
```

## Quick start (new split version)

### 1) Run the backend (FastAPI)

```bash
cd backend
python -m venv .venv
# Windows PowerShell:
.venv\Scripts\Activate.ps1
pip install -r requirements.txt
uvicorn app.main:app --reload --port 8000
```

Backend URLs:
- API: http://localhost:8000
- Swagger UI: http://localhost:8000/docs

### 2) Run the frontend (static HTML/CSS/JS)

```bash
cd frontend
python -m http.server 5500
```

Open: http://localhost:5500

The frontend is configured to call `http://localhost:8000` by default (see `frontend/app.js`).

## Notes

- CORS is enabled in the backend for local frontend development (configurable via `VOICEBOX_CORS_ORIGINS`).
- Auth is demo-only (`admin123` / `dean123` by default) for learning purposes.
- The backend stores data in a local SQLite DB (`voicebox.db`) by default.
- `backend/` and `frontend/` are structured so they can be moved into separate Git repositories later.
