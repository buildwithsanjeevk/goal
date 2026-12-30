from fastapi import (
    APIRouter, 
    Depends, 
    HTTPException, 
    status
)
from sqlalchemy.orm import Session

from groq import (
    RateLimitError,
    APIConnectionError,
    APIStatusError,
    AuthenticationError,
)

from app.database.database import get_db
from app.core.security import get_current_user

from app.chat.schema import (
    CreateSessionRequest,
    SessionListResponse,
    SessionResponse,

    SendMessageRequest,
    MessageResponse,
    MessageListResponse
)
from app.chat.service import (
    create_chat_session, 
    get_user_sessions, 
    get_session_by_id,
    delete_chat_session,

    save_message,
    get_session_messages,
    generate_ai_response,
    build_llm_messages,
    get_session_messages_count,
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

@router.post(
    "/sessions/{session_id}/messages",
    response_model=MessageResponse,
)
def send_message(
    session_id: int,
    request: SendMessageRequest,
    db: Session = Depends(get_db),
    current_user =  Depends(get_current_user)
):
    # 1. verify session ownership
    session =  get_session_by_id(
        db=db,
        session_id=session_id,
        user_id=current_user.id
    )
    if not session:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Session not found"
        )
    # 2. save user message
    save_message(
        db=db,
        session_id=session_id,
        role="user",
        content=request.content
    )

    # 3. get all messages for the session
    history = get_session_messages(
        db=db,
        session_id=session_id
    )

    # 4. build messages for LLM
    llm_messages = build_llm_messages(history)

    # 5. generate AI response
    try:
        ai_response = generate_ai_response(llm_messages)
    except AuthenticationError:
        raise HTTPException(
            status_code=status.HTTP_502_BAD_GATEWAY,
            detail="Authentication failed with the AI service"
        )
    except RateLimitError:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="Rate limit exceeded for the AI service"
        )
    except APIConnectionError:
        raise HTTPException(
            status_code=503,
            detail="AI service unavailable"
        )

    except APIStatusError:
        raise HTTPException(
            status_code=502,
            detail="AI provider returned an error"
        )
    # 6. save AI response
    assistant_message = save_message(
        db=db,
        session_id=session_id,
        role="assistant",
        content=ai_response
    )

    return MessageResponse(
        id=assistant_message.id,
        role=assistant_message.role,
        content=assistant_message.content,
        timestamp=assistant_message.created_at
    )

@router.get(
    "/sessions/{session_id}/messages",
    response_model=MessageListResponse
)
def get_messages(
    session_id: int,
    db: Session = Depends(get_db),
    current_user = Depends(get_current_user)
):
    # 1. Verify session ownership
    session = get_session_by_id(
        db=db,
        session_id=session_id,
        user_id=current_user.id
    )

    if session is None:
        raise HTTPException(
            status_code=404,
            detail="Chat session not found"
        )

    # 2. Get messages
    messages = get_session_messages(
        db=db,
        session_id=session_id
    )

    # 3. Get total count
    total = get_session_messages_count(
        db=db,
        session_id=session_id
    )

    message_responses = [
        MessageResponse(
            id=message.id,
            role=message.role,
            content=message.content,
            timestamp=message.created_at
        )
        for message in messages
    ]

    return {
        "messages": message_responses,
        "total": total
    }