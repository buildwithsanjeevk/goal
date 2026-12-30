from chatbot import Chatbot
from config import SYSTEM_PROMPT

def main():
    chatbot = Chatbot(SYSTEM_PROMPT)
    print("==========================")
    print("Welcome to Python AI Chatbot!")
    print("==========================")

    while True:
        try:
            user_input = input("\nYou: ").strip()
            if user_input.lower() in ["exit", "quit"]:
                print("Exiting the chatbot. Goodbye!")
                break
            elif user_input == "":
                print("Please enter a message.")
                continue

            chatbot.chat(user_input)
        except KeyboardInterrupt:
            print("\nExiting the chatbot. Goodbye!")
            break

if __name__ == "__main__":
    main()