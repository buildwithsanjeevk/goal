
import os
from dotenv import load_dotenv
from groq import (
    Groq,
    AuthenticationError,
    RateLimitError,
    APIConnectionError,
    APIStatusError
)

# Load environment variables
load_dotenv()

api_key = os.getenv("GROQ_API_KEY")
model = os.getenv("GROQ_MODEL", "openai/gpt-oss-20b")

if not api_key:
    raise ValueError("GROQ_API_KEY is missing from .env file")

client = Groq(api_key=api_key)

SYSTEM_PROMPT = """
You are a helpful AI assistant.
You are an experienced backend developer.
Explain technical concepts in simple Hindi
with practical examples.
"""

messages = [
    {
        "role": "system",
        "content": SYSTEM_PROMPT
    }
]

print("Chatbot started! Type 'exit' to quit.\n")

while True:

    try:
        user_input = input("You: ")

        if user_input.lower() == "exit":
            print("Chatbot: Goodbye!")
            break

        messages.append({
            "role": "user",
            "content": user_input
        })

        # Streaming API call
        stream = client.chat.completions.create(
            model=model,
            messages=messages,
            temperature=0.3,
            max_tokens=500,
            stream=True
        )

        print("\nBot: ", end="", flush=True)

        ai_response = ""

        # Receive response in chunks
        for chunk in stream:
            content = chunk.choices[0].delta.content

            if content:
                print(content, end="", flush=True)
                ai_response += content

        print("\n")

        # Save complete response in history
        messages.append({
            "role": "assistant",
            "content": ai_response
        })

    except AuthenticationError:
        print("\nError: Invalid API key. Please check GROQ_API_KEY.")

    except RateLimitError:
        print("\nError: Rate limit exceeded. Please try again later.")

    except APIConnectionError:
        print("\nError: Network connection failed. Check your internet.")

    except APIStatusError as error:
        print(f"\nAPI Error: HTTP {error.status_code}")

    except KeyboardInterrupt:
        print("\n\nChatbot stopped by user.")
        break

    except Exception as error:
        print(f"\nUnexpected error: {error}")
