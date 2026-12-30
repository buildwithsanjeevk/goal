from groq import (
    Groq,
    AuthenticationError,
    RateLimitError,
    APIConnectionError,
    APIStatusError,
)

from config import API_KEY, MODEL_NAME
from utils.history import ConversationHistory

class Chatbot:
    def __init__(self, system_prompt):
        if not API_KEY or not MODEL_NAME:
            raise ValueError("API_KEY and MODEL_NAME must be set in the environment variables.")
        
        self.client = Groq(api_key=API_KEY)
        self.model = MODEL_NAME
        self.history = ConversationHistory(system_prompt)
    
    def chat(self, user_input):
        self.history.add_user_message(user_input)
        self.history.trim()
        
        try:
            stream = self.client.chat.completions.create(
                model=self.model,
                messages=self.history.get_messages(),
                temperature=0.3,
                max_tokens=600,
                stream=True

            )

            print("\nBot:", end="", flush=True)
            
            ai_response = ""
            for chunk in stream:
                content = chunk.choices[0].delta.content
                if content:
                    print(content, end="", flush=True)
                    ai_response += content

            print("\n")  # New line after the response

            self.history.add_assistant_message(ai_response)
        
        except AuthenticationError:
            print("Authentication failed. Please check your API key.")
        except RateLimitError:
            print("Rate limit exceeded. Please try again later.")
        except APIConnectionError:
            print("Failed to connect to the API. Please check your network connection.")
        except APIStatusError as e:
            print(f"API returned an error: {e}")
        except Exception as e:
            print(f"An unexpected error occurred: {e}")
