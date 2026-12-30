from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session

from app.database.database import get_db
from app.core.security import get_current_user

from app.chat.schema import (
    CreateSessionRequest,
    SessionListResponse,
    SessionResponse,
)
from app.chat.service import (
    create_chat_session, 
    get_user_sessions, 
    get_session_by_id,
    delete_chat_session
)

router = APIRouter(
    prefix="/chat",
    tags=["Chat"]
)

@router.post(
    "/sessions",
    response_model=SessionResponse,
    status_code=status.HTTP_201_CREATED
)
def create_session(
    request: CreateSessionRequest,
    db: Session = Depends(get_db),
    current_user = Depends(get_current_user)
):
    session = create_chat_session(
        db=db,
        user_id=current_user.id,
        title=request.title
    )
    return SessionResponse(
        id=session.id,
        title=session.title
    )

@router.get(
    "/sessions",
    response_model=list[SessionListResponse],
    status_code=status.HTTP_200_OK
)
def list_sessions(
    db: Session = Depends(get_db),
    current_user = Depends(get_current_user)
):
    return get_user_sessions(
        db=db,
        user_id=current_user.id
    )

@router.get(
    "/sessions/{session_id}",
    response_model=SessionResponse,
    status_code=status.HTTP_200_OK
)
def get_session(
    session_id: int,
    db: Session = Depends(get_db),
    current_user = Depends(get_current_user)
):
    session = get_session_by_id(
        db=db,
        session_id=session_id,
        user_id=current_user.id
    )
    if not session:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Session not found"
        )
    return session


@router.delete(
    "/sessions/{session_id}",
)
def delete_session(
    session_id: int,
    db: Session = Depends(get_db),
    current_user = Depends(get_current_user)
):
    is_deleted = delete_chat_session(
        db=db,
        session_id=session_id,
        user_id=current_user.id
    )
    if not is_deleted:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Session not found"
        )
    return {
        "message": "Session deleted successfully"
    }
