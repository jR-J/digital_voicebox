# VoiceBox Frontend (HTML/CSS/JS)

Simple standalone frontend for the VoiceBox FastAPI backend.

## Run

You can open `index.html` directly, but it's better to serve it locally:

```bash
cd frontend
python -m http.server 5500
```

Then open: http://localhost:5500

## Backend connection

The frontend expects the API at `http://localhost:8000` by default.
To change it, edit `API_BASE_URL` at the top of `app.js`.

Make sure the FastAPI backend is running and CORS allows your frontend origin.
