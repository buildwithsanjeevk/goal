from pydantic import BaseModel, Field

class CreateSessionRequest(BaseModel):
    title: str = Field(
        default="New Chat",
        min_length=1,
        max_length=255,
    )

class SessionResponse(BaseModel):
    id: int
    title: str

class SessionListResponse(BaseModel):
    sessions: list[SessionResponse]