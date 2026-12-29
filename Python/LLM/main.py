import os
from dotenv import load_dotenv
from openai import OpenAI

# Load environment variables
load_dotenv()

# Read NVIDIA API key
api_key = os.getenv("NVIDIA_API_KEY")

if not api_key:
    raise ValueError("NVIDIA_API_KEY is missing")

# Create NVIDIA API client
client = OpenAI(
    base_url="https://integrate.api.nvidia.com/v1",
    api_key=api_key
)


# Send request to LLM
response = client.chat.completions.create(
    model="nvidia/nemotron-3.5-lightning-30b-a3b",
    messages=[
        {
            "role": "system",
            "content": "You are a helpful programming teacher."
        },
        {
            "role": "user",
            "content": "Explain Node.js in simple Hindi."
        }
    ],
    temperature=0.3,
    max_tokens=5000
)
# Extract LLM response
answer = response.choices[0].message.content

print("AI Response:")
print(answer)

print("Input tokens:", response.usage.prompt_tokens)
print("Output tokens:", response.usage.completion_tokens)
print("Total tokens:", response.usage.total_tokens)