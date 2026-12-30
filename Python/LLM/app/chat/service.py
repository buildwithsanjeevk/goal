from sqlalchemy.orm import Session
from app.database.models import ChatSession

def create_chat_session(
        db: Session,
        user_id: int,
        title: str = "New Chat"
):
    new_session = ChatSession(
        user_id=user_id,
        title=title
    )
    db.add(new_session)
    db.commit()
    db.refresh(new_session)
    
    return new_session

def get_user_sessions(
    db: Session, 
    user_id: int
):
    return (
        db.query(ChatSession)
        .filter(ChatSession.user_id == user_id)
        .order_by(ChatSession.id.desc())
        .all() 
    )

def get_session_by_id(
    db: Session, 
    session_id: int,
    user_id: int
):
    return (
        db.query(ChatSession)
        .filter(
            ChatSession.id == session_id, 
            ChatSession.user_id == user_id
        )
        .first()
    )

def delete_chat_session(
    db: Session, 
    session_id: int,
    user_id: int
):
    session = db.query(ChatSession).filter(
                    ChatSession.id == session_id, 
                    ChatSession.user_id == user_id
                ).first()
    if session is None:
        return False
    
    db.delete(session)
    db.commit()
    return True
    