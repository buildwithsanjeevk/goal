from pydantic import BaseModel, Field
from datetime import datetime
from typing import List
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
    id: int
    title: str


class SendMessageRequest(BaseModel):
    content: str = Field(
        min_length=1,
        max_length=1000,
    )

class MessageResponse(BaseModel):
    id: int
    role: str
    content: str
    timestamp: datetime

class MessageListResponse(BaseModel):
    messages: List[MessageResponse]
    total: int