from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session

from app.database.database import get_db
from app.auth.schemas import (
    RegisterRequest, 
    RegisterResponse,
    LoginRequest,
    TokenResponse
)
from app.auth.service import register_user, authenticate_user
from app.core.security import create_access_token, get_current_user

router = APIRouter(
    prefix="/auth",
    tags=["Authentication"]
)

@router.post(
    "/login",
    response_model=TokenResponse,
    status_code=status.HTTP_200_OK
)
def login(
    request: LoginRequest,
    db: Session =  Depends(get_db)
):
    user = authenticate_user(
        db, 
        request.email, 
        request.password
    )
    if not user:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid email or password"
        )
    access_token = create_access_token(user.id)
    return TokenResponse(
        access_token=access_token,
        token_type="bearer"
    )

@router.post(
    "/register", 
    response_model=RegisterResponse,
    status_code=status.HTTP_201_CREATED
)
def register(
    request: RegisterRequest, 
    db: Session = Depends(get_db)
):
    try:
        user = register_user(
            db, 
            request.email, 
            request.password
        )
        if user is None:
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail="Failed to register user"
            )
        return RegisterResponse(
            id=user.id,
            email=user.email,
            message="User registered successfully"
        )
    except ValueError as e:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail=str(e)
    )

@router.get(
    "/me",
    response_model=RegisterResponse,
    status_code=status.HTTP_200_OK
)
def get_current_user_info(
    current_user = Depends(get_current_user)
):
    return RegisterResponse(
        id=current_user.id,
        email=current_user.email,
        message="Current user info retrieved successfully"
    )