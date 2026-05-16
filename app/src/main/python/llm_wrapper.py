import os
import json
import requests
from typing import Dict, Any

# =========================
# 🔑 CONFIGURATION
# =========================
# Note: It is best practice to use environment variables for API keys.
# Ensure the required API key is set in your .env or system environment.
GROQ_API_KEY = os.getenv("GROQ_API_KEY", "your_fallback_key_here")
URL = "https://api.groq.com/openai/v1/chat/completions"
HEADERS = {
    "Authorization": f"Bearer {GROQ_API_KEY}",
    "Content-Type": "application/json"
}

def rule_fallback(risk: Dict[str, Any], error_message: str = None) -> Dict[str, Any]:
    """Provides a safe fallback response if the LLM API fails."""
    reasoning = f"API Error Fallback for telemetry: {json.dumps(risk)}"
    if error_message:
        reasoning += f" - Specific Error: {error_message}"
    return {
        "chat_response": (
            "404 Error \n"
            "API key limit exhausted : Please try again later"
        ),
        "action": "NONE",
        "urgency": "LOW",
        "value": None,
        "notification_message": "Offline mode active.",
        "confidence": 1.0,
        "reasoning_summary": reasoning
    }

def call_sleep_agent(risk_bundle: Dict[str, Any]) -> Dict[str, Any]:
    """
    Calls the LLM (Groq) using action_planner.txt for prompt instructions.

    Args:
        risk_bundle: Dictionary containing user_query and telemetry data.
    """
    user_query = risk_bundle.get("user_query", "Check my sleep status.")

    # 1. Load the action planner instructions safely
    try:
        # Using absolute path logic to ensure 'prompts' folder is found correctly
        base_dir = os.path.dirname(os.path.abspath(__file__))
        planner_path = os.path.join(base_dir, 'prompts', 'action_planner.txt')

        if os.path.exists(planner_path):
            with open(planner_path, 'r', encoding='utf-8') as f:
                planner_instructions = f.read()
        else:
            planner_instructions = "You are a sleep expert. Analyze telemetry and answer the user."

    except Exception as e:
        print(f"Error loading planner file: {e}")
        planner_instructions = "You are a sleep expert. Answer the user's question."

    # 2. Prepare the system content including telemetry as context
    system_content = (
        f"{planner_instructions}\n\n"
        f"CURRENT TELEMETRY CONTEXT: {json.dumps(risk_bundle)}"
    )

    # 3. Construct the API Payload
    payload = {
        "model": "llama3-8b-8192",
        "messages": [
            {
                "role": "system",
                "content": system_content
            },
            {
                "role": "user",
                "content": user_query
            }
        ],
        "response_format": {"type": "json_object"},
        "temperature": 0.85
    }

    # 4. Execute the Request
    try:
        # Added a timeout to prevent the app from hanging indefinitely
        response = requests.post(URL, headers=HEADERS, json=payload, timeout=12)
        response.raise_for_status()

        result_json = response.json()
        raw_text = result_json["choices"][0]["message"]["content"]

        decision = json.loads(raw_text)
        decision["_source"] = "GROQ_LLM"
        return decision

    except (requests.exceptions.RequestException, json.JSONDecodeError, KeyError) as e:
        print(f"⚠️ Agentic Brain Error: {e}")
        fb = rule_fallback(risk_bundle, error_message=str(e))
        fb["_source"] = "RULE_FALLBACK"
        return fb