# VoiceBox Frontend (HTML/CSS/JS)

Simple standalone frontend for the VoiceBox FastAPI backend.

## Pages
- `index.html` — Student page (submit feedback/complaints only, no sign-in)
- `admin.html` — Admin/Dean sign-in page (demo login) + complaint management dashboard

## Run

Serve the folder locally:

```bash
cd frontend
python -m http.server 5500
```

Then open:
- Student page: http://localhost:5500/index.html
- Admin page: http://localhost:5500/admin.html

## Backend connection

The frontend expects the API at `http://localhost:8000` by default.
To change it, edit `API_BASE_URL` at the top of `student.js` and `admin.js`.

Make sure the FastAPI backend is running and CORS allows your frontend origin.
