from __future__ import annotations

import random
import time
from typing import Optional

from .db import get_connection
from .schemas import (
    SCHOOL_DISPLAY_NAMES,
    ComplaintCreate,
    ComplaintOut,
    ComplaintStatus,
    School,
)


def _now_ms() -> int:
    return int(time.time() * 1000)


def _generate_tracking_code(conn) -> str:
    for _ in range(20):
        code = f"NKB-{random.randint(1000, 9999)}"
        exists = conn.execute(
            "SELECT 1 FROM complaints WHERE tracking_code = ?", (code,)
        ).fetchone()
        if not exists:
            return code
    # Fallback (very unlikely collision storm)
    return f"NKB-{_now_ms() % 1000000:06d}"


def _row_to_complaint(row) -> ComplaintOut:
    school = School(row["school"])
    return ComplaintOut(
        tracking_code=row["tracking_code"],
        school=school,
        school_display_name=SCHOOL_DISPLAY_NAMES[school],
        category=row["category"],
        description=row["description"],
        status=ComplaintStatus(row["status"]),
        timestamp=row["timestamp"],
        resolved_timestamp=row["resolved_timestamp"],
    )


def add_audit_log(event_type: str, details: str, timestamp: Optional[int] = None) -> None:
    ts = _now_ms() if timestamp is None else timestamp
    with get_connection() as conn:
        conn.execute(
            "INSERT INTO audit_logs (event_type, details, timestamp) VALUES (?, ?, ?)",
            (event_type, details, ts),
        )


def create_complaint(payload: ComplaintCreate) -> ComplaintOut:
    now = _now_ms()
    with get_connection() as conn:
        tracking_code = _generate_tracking_code(conn)
        conn.execute(
            """
            INSERT INTO complaints
            (tracking_code, school, category, description, status, timestamp, resolved_timestamp)
            VALUES (?, ?, ?, ?, ?, ?, NULL)
            """,
            (
                tracking_code,
                payload.school.value,
                payload.category,
                payload.description.strip(),
                ComplaintStatus.PENDING.value,
                now,
            ),
        )
        row = conn.execute(
            "SELECT * FROM complaints WHERE tracking_code = ?", (tracking_code,)
        ).fetchone()

    complaint = _row_to_complaint(row)
    add_audit_log(
        "COMPLAINT_SUBMITTED",
        f"Code: {complaint.tracking_code} | School: {complaint.school_display_name} | Category: {complaint.category}",
        timestamp=now,
    )
    return complaint


def list_complaints(school: Optional[School] = None, status: Optional[ComplaintStatus] = None) -> list[ComplaintOut]:
    query = "SELECT * FROM complaints"
    clauses = []
    params: list[object] = []
    if school is not None:
        clauses.append("school = ?")
        params.append(school.value)
    if status is not None:
        clauses.append("status = ?")
        params.append(status.value)
    if clauses:
        query += " WHERE " + " AND ".join(clauses)
    query += " ORDER BY timestamp DESC"

    with get_connection() as conn:
        rows = conn.execute(query, params).fetchall()
    return [_row_to_complaint(row) for row in rows]


def get_complaint(tracking_code: str) -> Optional[ComplaintOut]:
    with get_connection() as conn:
        row = conn.execute(
            "SELECT * FROM complaints WHERE tracking_code = ?", (tracking_code,)
        ).fetchone()
    return _row_to_complaint(row) if row else None


def update_complaint_status(tracking_code: str, new_status: ComplaintStatus) -> Optional[ComplaintOut]:
    now = _now_ms()
    resolved_ts = now if new_status == ComplaintStatus.RESOLVED else None
    with get_connection() as conn:
        cur = conn.execute(
            """
            UPDATE complaints
            SET status = ?, resolved_timestamp = ?
            WHERE tracking_code = ?
            """,
            (new_status.value, resolved_ts, tracking_code),
        )
        if cur.rowcount == 0:
            return None
        row = conn.execute(
            "SELECT * FROM complaints WHERE tracking_code = ?", (tracking_code,)
        ).fetchone()

    complaint = _row_to_complaint(row)
    add_audit_log(
        "STATUS_CHANGED",
        f"Complaint {tracking_code} updated to status: {new_status.value}",
        timestamp=now,
    )
    return complaint


def delete_complaint(tracking_code: str) -> tuple[bool, str]:
    with get_connection() as conn:
        row = conn.execute(
            "SELECT status FROM complaints WHERE tracking_code = ?", (tracking_code,)
        ).fetchone()
        if not row:
            return False, "not_found"
        if row["status"] != ComplaintStatus.RESOLVED.value:
            return False, "not_resolved"

        deleted = conn.execute(
            "DELETE FROM complaints WHERE tracking_code = ? AND status = ?",
            (tracking_code, ComplaintStatus.RESOLVED.value),
        ).rowcount

    if deleted:
        add_audit_log("COMPLAINT_DELETED", f"Resolved complaint deleted: {tracking_code}")
        return True, "deleted"
    return False, "not_found"


def list_audit_logs(limit: int = 200) -> list[dict]:
    with get_connection() as conn:
        rows = conn.execute(
            "SELECT id, event_type, details, timestamp FROM audit_logs ORDER BY timestamp DESC LIMIT ?",
            (limit,),
        ).fetchall()
    return [dict(row) for row in rows]


def purge_expired_resolved(retention_ms: int) -> list[str]:
    threshold = _now_ms() - retention_ms
    deleted_codes: list[str] = []
    with get_connection() as conn:
        rows = conn.execute(
            """
            SELECT tracking_code FROM complaints
            WHERE status = 'RESOLVED' AND resolved_timestamp IS NOT NULL AND resolved_timestamp < ?
            """,
            (threshold,),
        ).fetchall()
        codes = [row["tracking_code"] for row in rows]
        for code in codes:
            cur = conn.execute(
                """
                DELETE FROM complaints
                WHERE tracking_code = ? AND status = 'RESOLVED'
                  AND resolved_timestamp IS NOT NULL AND resolved_timestamp < ?
                """,
                (code, threshold),
            )
            if cur.rowcount > 0:
                deleted_codes.append(code)

    for code in deleted_codes:
        add_audit_log("COMPLAINT_AUTO_PURGED", f"Resolved complaint auto-purged: {code}")
    return deleted_codes
