# VirtualChat 0.3.1 — local AI

Android app configured to use a local llama.cpp server running in Termux on the same phone.

1. Start Termux and run `llama-server -m ~/models/qwen2.5-3b-instruct-q4_k_m.gguf -c 4096 --host 127.0.0.1 --port 8080`.
2. Keep the Termux server session running.
3. In VirtualChat settings, use `http://127.0.0.1:8080/v1/chat/completions` as the endpoint.
4. No access token is required for the local loopback server.

The app sends recent chat history (up to 24 messages) using the OpenAI-compatible chat-completions format.
