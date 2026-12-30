from fastapi import FastAPI

from app.database.database import engine, Base
from app.auth.router import router as auth_router

# Create the database tables
Base.metadata.create_all(bind=engine)

app = FastAPI(
    title="Multi User AI Chatbot",
    description="AI Chatbot with Authentication",
    version="1.0.0",
)

app.include_router(auth_router)
@app.get("/")
def home():
    return {
        "message": "AI Chatbot API is running!"
    }

# import random
# from typing import Optional

# from fastapi import FastAPI, HTTPException, Path, Query, status
# from pydantic import BaseModel, Field

# app = FastAPI(
#     title="Multi User AI Chatbot",
#     description="AI Chatbot with Authentication",
#     version="1.0.0",
# )


# items: list[str] = []


# class ItemPayload(BaseModel):
#     name: str = Field(min_length=1, max_length=100)


# @app.get("/")
# def home():
#     return {"message": "AI Chatbot API is running!"}


# @app.get("/health")
# def health_check():
#     return {"status": "healthy"}


# @app.get("/random/{max_value}")
# def get_random_number(max_value: int = Path(ge=0)):
#     return {"number": random.randint(0, max_value)}


# @app.get("/random-between")
# def get_random_number_between(
#     min_value: int = Query(),
#     max_value: int = Query(),
# ):
#     if min_value > max_value:
#         raise HTTPException(
#             status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
#             detail="min_value must be less than or equal to max_value",
#         )
#     return {"number": random.randint(min_value, max_value)}


# @app.get("/items")
# def get_randomized_items(count: Optional[int] = Query(default=None, ge=1)):
#     if count is None:
#         return {"items": random.sample(items, k=len(items))}
#     return {"items": random.sample(items, k=min(count, len(items)))}


# @app.post("/items", status_code=status.HTTP_201_CREATED)
# def add_item(payload: ItemPayload):
#     name = payload.name.strip()
#     if not name:
#         raise HTTPException(
#             status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
#             detail="Item name cannot be blank",
#         )
#     if name in items:
#         raise HTTPException(
#             status_code=status.HTTP_409_CONFLICT,
#             detail="Item already exists",
#         )
#     items.append(name)
#     return {"name": name}


# @app.put("/items/{update_item_name}")
# def update_item(update_item_name: str, payload: ItemPayload):
#     if update_item_name not in items:
#         raise HTTPException(
#             status_code=status.HTTP_404_NOT_FOUND,
#             detail="Item not found",
#         )

#     new_name = payload.name.strip()
#     if not new_name:
#         raise HTTPException(
#             status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
#             detail="Item name cannot be blank",
#         )
#     if new_name != update_item_name and new_name in items:
#         raise HTTPException(
#             status_code=status.HTTP_409_CONFLICT,
#             detail="Item already exists",
#         )

#     items[items.index(update_item_name)] = new_name
#     return {"name": new_name}


# @app.delete("/items/{item}")
# def delete_item(item: str):
#     if item not in items:
#         raise HTTPException(
#             status_code=status.HTTP_404_NOT_FOUND,
#             detail="Item not found",
#         )
#     items.remove(item)
#     return {"message": f"Deleted '{item}'"}