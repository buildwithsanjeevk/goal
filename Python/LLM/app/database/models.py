
from sqlalchemy import (
    Column,
    Integer, 
    String, 
    ForeignKey,
    DateTime, 
    Text
)
from sqlalchemy.sql import func
from sqlalchemy.orm import relationship

from app.database.database import Base

class User(Base):
    __tablename__ = "users"

    id = Column(
        Integer, 
        primary_key=True, 
        index=True
    )
    email = Column(
        String, 
        unique=True, 
        index=True,
        nullable=False
    )
    password_hash = Column(
        String(255),
        nullable=False
    )    
    

class ChatSession(Base):
    __tablename__ = "chat_sessions"

    id = Column(
        Integer, 
        primary_key=True, 
        index=True
    )
    user_id = Column(
        Integer, 
        ForeignKey("users.id"),
        nullable=False
    )
    title = Column(
        String(255),
        nullable=False,
        default="New Chat"
    )

    messages = relationship(
        "Message", 
        back_populates="chat_session", 
        cascade="all, delete-orphan"
    )

class Message(Base):
    __tablename__ = "messages"

    id = Column(
        Integer, 
        primary_key=True, 
        index=True
    )
    session_id = Column(
        Integer, 
        ForeignKey("chat_sessions.id"),
        nullable=False,
        index=True
    )
    role = Column(
        String(50),
        nullable=False
    )
    content = Column(
        Text,
        nullable=False
    )
    created_at = Column(
        DateTime,
        nullable=False,
        server_default=func.now()
    )

    session = relationship(
        "ChatSession",
        back_populates="messages"
    )    