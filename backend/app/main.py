from __future__ import annotations

from typing import Optional

from fastapi import FastAPI, HTTPException, Query
from fastapi.middleware.cors import CORSMiddleware

from .config import settings
from .db import init_db
from .schemas import (
    SCHOOL_DISPLAY_NAMES,
    AuditLogOut,
    ComplaintCreate,
    ComplaintOut,
    ComplaintStatus,
    ComplaintStatusUpdate,
    LoginRequest,
    LoginResponse,
    MessageResponse,
    School,
    SchoolOut,
)
from .services import (
    create_complaint,
    delete_complaint,
    get_complaint,
    list_audit_logs,
    list_complaints,
    purge_expired_resolved,
    update_complaint_status,
)

app = FastAPI(
    title=settings.app_name,
    version="1.0.0",
    description=(
        "Standalone FastAPI backend for Digital VoiceBox. "
        "Provides complaint submission, admin management, audit logs, and demo auth."
    ),
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=settings.cors_origins or ["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


@app.on_event("startup")
def on_startup() -> None:
    init_db()


@app.get("/", response_model=MessageResponse, tags=["system"])
def root() -> MessageResponse:
    return MessageResponse(message="VoiceBox API is running. See /docs for Swagger UI.")


@app.get("/health", response_model=MessageResponse, tags=["system"])
def health() -> MessageResponse:
    return MessageResponse(message="ok")


@app.get("/schools", response_model=list[SchoolOut], tags=["meta"])
def get_schools() -> list[SchoolOut]:
    return [SchoolOut(code=s, display_name=SCHOOL_DISPLAY_NAMES[s]) for s in School]


@app.post("/auth/login", response_model=LoginResponse, tags=["auth"])
def login(payload: LoginRequest) -> LoginResponse:
    # Demo-only auth for learning. Do not use as production authentication.
    if payload.role == "super_admin":
        if payload.password != settings.super_admin_password:
            raise HTTPException(status_code=401, detail="Invalid credentials")
        return LoginResponse(
            authenticated=True,
            role="super_admin",
            school=None,
            school_display_name=None,
            message="Super admin authenticated (demo).",
        )

    # dean role
    if payload.school is None:
        raise HTTPException(status_code=400, detail="School is required for dean login")
    if payload.password != settings.dean_password:
        raise HTTPException(status_code=401, detail="Invalid credentials")

    return LoginResponse(
        authenticated=True,
        role="dean",
        school=payload.school,
        school_display_name=SCHOOL_DISPLAY_NAMES[payload.school],
        message="Dean authenticated (demo).",
    )


@app.post("/complaints", response_model=ComplaintOut, status_code=201, tags=["complaints"])
def submit_complaint(payload: ComplaintCreate) -> ComplaintOut:
    return create_complaint(payload)


@app.get("/complaints", response_model=list[ComplaintOut], tags=["complaints"])
def get_complaints(
    school: Optional[School] = Query(None),
    status: Optional[ComplaintStatus] = Query(None),
) -> list[ComplaintOut]:
    # Keep behavior simple and transparent for now: purge expired resolved on read.
    purge_expired_resolved(settings.resolved_retention_ms)
    return list_complaints(school=school, status=status)


@app.get("/complaints/{tracking_code}", response_model=ComplaintOut, tags=["complaints"])
def get_complaint_by_code(tracking_code: str) -> ComplaintOut:
    purge_expired_resolved(settings.resolved_retention_ms)
    complaint = get_complaint(tracking_code)
    if not complaint:
        raise HTTPException(status_code=404, detail="Complaint not found")
    return complaint


@app.patch("/complaints/{tracking_code}/status", response_model=ComplaintOut, tags=["complaints"])
def patch_complaint_status(tracking_code: str, payload: ComplaintStatusUpdate) -> ComplaintOut:
    complaint = update_complaint_status(tracking_code, payload.status)
    if not complaint:
        raise HTTPException(status_code=404, detail="Complaint not found")
    return complaint


@app.delete("/complaints/{tracking_code}", response_model=MessageResponse, tags=["complaints"])
def remove_complaint(tracking_code: str) -> MessageResponse:
    ok, reason = delete_complaint(tracking_code)
    if ok:
        return MessageResponse(message=f"Complaint {tracking_code} deleted.")
    if reason == "not_found":
        raise HTTPException(status_code=404, detail="Complaint not found")
    if reason == "not_resolved":
        raise HTTPException(status_code=400, detail="Only RESOLVED complaints can be deleted")
    raise HTTPException(status_code=400, detail="Unable to delete complaint")


@app.post("/maintenance/purge-resolved", response_model=dict, tags=["maintenance"])
def purge_resolved() -> dict:
    deleted = purge_expired_resolved(settings.resolved_retention_ms)
    return {"deleted_count": len(deleted), "deleted_tracking_codes": deleted}


@app.get("/audit-logs", response_model=list[AuditLogOut], tags=["audit"])
def get_audit_logs(limit: int = Query(200, ge=1, le=1000)) -> list[AuditLogOut]:
    return [AuditLogOut(**row) for row in list_audit_logs(limit=limit)]
