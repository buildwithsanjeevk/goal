MAX_TURNS = 5  # Maximum number of turns to keep in history

class ConversationHistory:
    def __init__(self, system_prompt):
        self.messages = [{"role": "system", "content": system_prompt}]

    def add_user_message(self, content):
        self.messages.append({"role": "user", "content": content})
    
    def add_assistant_message(self, content):
        self.messages.append({"role": "assistant", "content": content}) 
    
    def trim(self):
        if len(self.messages) > MAX_TURNS *2 + 1:  # +1 for the system prompt
            system_prompt = self.messages[0]
            conversation = self.messages[1:]  # Exclude system prompt
            conversation = conversation[-(MAX_TURNS * 2):]  # Keep last MAX_TURNS user-assistant pairs
            self.messages = [system_prompt] + conversation
    
    def get_messages(self):
        return self.messages