# Sleep Agent App

Sleep Agent App is a comprehensive Android-based sleep optimization platform that combines traditional sleep tracking with an "Agentic AI" brain to provide personalized advice and automated scheduling.

## 🌟 Features

- **🤖 AI Sleep Agent**: Integrated with Groq (Llama 3) to analyze your sleep telemetry and provide actionable insights. The agent can suggest schedule changes, tasks, and lifestyle adjustments.
- **☕ Caffeine Tracker**: Log your caffeine intake and see a mathematical prediction of its metabolic decay and impact on your sleep quality.
- **🎵 White Noise Generator**: A selection of soothing sounds to help you fall asleep faster and stay asleep longer.
- **📅 Smart Scheduler**: Manage your sleep and wake cycles with an intelligent interface that understands your needs.
- **📊 Data Visualization**: Clear, interactive charts and telemetry data to help you understand your sleep patterns over time.
- **🛡️ Sleep Guard**: Background services that monitor and protect your sleep environment.

## 🛠️ Technology Stack

- **Android**: Native Java development for high performance and system integration.
- **Python (Chaquopy)**: Powers the backend logic and LLM integration directly on the device.
- **Groq AI**: Utilizes the Llama 3 8B model for fast, intelligent reasoning and "agentic" decision-making.
- **Gradle**: Robust build management for both Java and Python components.

## 🚀 Getting Started

### Prerequisites
- Android Studio Ladybug or newer.
- A Groq API Key (Set in `app/src/main/python/.env`).

### Installation
1. Clone the repository:
   ```bash
   git clone https://github.com/parallaxiz/SE_cp.git
   ```
2. Open the project in Android Studio.
3. Sync Gradle and ensure Chaquopy is properly configured.
4. Add your Groq API key to `app/src/main/python/.env`:
   ```env
   GROQ_API_KEY=your_api_key_here
   ```
5. Build and run the app on your device or emulator.

## 📁 Project Structure

- `app/src/main/java`: Core Android UI and system logic.
- `app/src/main/python`: LLM wrappers, prompts, and utility scripts.
- `app/src/main/res`: XML layouts, drawables, and design assets.

## 🤝 Contributing

Contributions are welcome! Please feel free to submit a Pull Request.

