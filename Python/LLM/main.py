import os
from datetime import datetime
from time import perf_counter

from dotenv import load_dotenv
from openai import OpenAI


def log_timing(event, started_clock):
    timestamp = datetime.now().astimezone().isoformat(timespec="milliseconds")
    elapsed = perf_counter() - started_clock
    print(f"[{timestamp}] {event} (+{elapsed:.3f}s)", flush=True)


# Load environment variables
load_dotenv()

# Read Groq API key
api_key = os.getenv("GROQ_API_KEY")
model = os.getenv("GROQ_MODEL", "openai/gpt-oss-20b")

if not api_key:
    raise ValueError("GROQ_API_KEY is missing")

# Create Groq API client
client = OpenAI(
    base_url="https://api.groq.com/openai/v1",
    api_key=api_key
)


# Send request to LLM
started_clock = perf_counter()
log_timing(
    f"API call started with {model}; Groq response ka wait kar rahe hain",
    started_clock,
)
stream = client.chat.completions.create(
    model=model,
    messages=[
        {
            "role": "system",
            "content": "You are a helpful programming teacher."
        },
        {
            "role": "user",
            "content": "Explain Node.js in simple Hindi but type in hinglish."
        }
    ],
    stream=True,
    temperature=0.3,
    max_completion_tokens=500
)

# Extract LLM response
usage = None
first_response_received = False
last_response_at = None
for chunk in stream:
    if chunk.usage is not None:
        usage = chunk.usage

    if not chunk.choices:
        continue

    content = chunk.choices[0].delta.content
    if content:
        if not first_response_received:
            log_timing("First response token received", started_clock)
            first_response_received = True
        last_response_at = datetime.now().astimezone()
        last_response_clock = perf_counter()
        print(content, end="", flush=True)

print()  # response ke baad newline
if last_response_at is not None:
    print(
        f"[{last_response_at.isoformat(timespec='milliseconds')}] "
        f"Last response token received (+{last_response_clock - started_clock:.3f}s)",
        flush=True,
    )
log_timing("Stream complete", started_clock)

if usage:
    print("Input tokens:", usage.prompt_tokens)
    print("Output tokens:", usage.completion_tokens)
    print("Total tokens:", usage.total_tokens)
else:
    print("Token usage was not included in the stream.")