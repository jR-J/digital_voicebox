from __future__ import annotations

from enum import Enum
from typing import Literal, Optional

from pydantic import BaseModel, ConfigDict, Field


class School(str, Enum):
    COMPUTING_AND_INFORMATICS = "COMPUTING_AND_INFORMATICS"
    BUSINESS_ADMINISTRATION = "BUSINESS_ADMINISTRATION"
    SCIENCES = "SCIENCES"
    LAW = "LAW"
    EDUCATION = "EDUCATION"
    INDUSTRIAL_ARTS_DESIGN = "INDUSTRIAL_ARTS_DESIGN"
    SOCIAL_SCIENCES = "SOCIAL_SCIENCES"


SCHOOL_DISPLAY_NAMES: dict[School, str] = {
    School.COMPUTING_AND_INFORMATICS: "School of Computing & Informatics",
    School.BUSINESS_ADMINISTRATION: "School of Business Administration",
    School.SCIENCES: "School of Sciences",
    School.LAW: "School of Law",
    School.EDUCATION: "School of Education",
    School.INDUSTRIAL_ARTS_DESIGN: "School of Industrial Arts and Design",
    School.SOCIAL_SCIENCES: "School of Social Sciences",
}


class ComplaintStatus(str, Enum):
    PENDING = "PENDING"
    UNDER_REVIEW = "UNDER_REVIEW"
    RESOLVED = "RESOLVED"


Category = Literal[
    "Academic Query",
    "Lecture Hall Facilities",
    "Sanitation & Water",
    "Timetable Collision",
    "General Suggestion",
]


class ComplaintCreate(BaseModel):
    school: School = Field(..., description="Target school/faculty")
    category: Category = Field(..., description="Complaint category")
    description: str = Field(..., min_length=1, max_length=4000, description="Feedback details")

    model_config = ConfigDict(
        json_schema_extra={
            "example": {
                "school": "COMPUTING_AND_INFORMATICS",
                "category": "Lecture Hall Facilities",
                "description": "Projector in Lab 2 is not working.",
            }
        }
    )


class ComplaintStatusUpdate(BaseModel):
    status: ComplaintStatus


class ComplaintOut(BaseModel):
    tracking_code: str
    school: School
    school_display_name: str
    category: str
    description: str
    status: ComplaintStatus
    timestamp: int = Field(..., description="Unix timestamp in milliseconds")
    resolved_timestamp: Optional[int] = Field(None, description="Unix timestamp in milliseconds")


class AuditLogOut(BaseModel):
    id: int
    event_type: str
    details: str
    timestamp: int = Field(..., description="Unix timestamp in milliseconds")


class LoginRequest(BaseModel):
    role: Literal["super_admin", "dean"]
    school: Optional[School] = Field(
        None,
        description="Required for dean role. Ignored for super_admin.",
    )
    password: str = Field(..., min_length=1)


class LoginResponse(BaseModel):
    authenticated: bool
    role: Literal["super_admin", "dean"]
    school: Optional[School] = None
    school_display_name: Optional[str] = None
    message: str


class SchoolOut(BaseModel):
    code: School
    display_name: str


class MessageResponse(BaseModel):
    message: str
