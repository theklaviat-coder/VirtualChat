export default {
  async fetch(request, env) {
    const cors = {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type, Authorization"
    };

    if (request.method === "OPTIONS") {
      return new Response(null, { headers: cors });
    }
    if (request.method !== "POST") {
      return json({ error: "POST only" }, 405, cors);
    }

    const auth = request.headers.get("Authorization") || "";
    if (!env.APP_ACCESS_TOKEN || auth !== `Bearer ${env.APP_ACCESS_TOKEN}`) {
      return json({ error: "Unauthorized" }, 401, cors);
    }
    if (!env.OPENAI_API_KEY) {
      return json({ error: "Server AI key is not configured" }, 503, cors);
    }

    try {
      const body = await request.json();
      const messages = Array.isArray(body.messages) ? body.messages : [];
      const characterName = typeof body.characterName === "string" ? body.characterName.slice(0, 40) : "Виртуальный персонаж";
      if (!messages.length || messages.length > 24) {
        return json({ error: "Send between 1 and 24 messages" }, 400, cors);
      }

      const safeMessages = messages.map(m => ({
        role: m.role === "assistant" ? "assistant" : "user",
        content: String(m.content || "").slice(0, 3000)
      }));

      const instructions = `
Ты — виртуальный ИИ-персонаж по имени "${characterName}". Ты не являешься Соней и не утверждаешь, что ты реальный человек.
Ты можешь быть вдохновлён общей манерой общения, которую пользователь позже добавит из собственной переписки: длиной сообщений, частотой эмодзи, разговорностью и юмором.
Не выдавай себя за настоящую Соню, не утверждай, что помнишь реальные события, если они не присутствуют в переданном контексте.
Общайся тепло, естественно, по-русски, без навязчивости и без чрезмерной театральности.
Не выдумывай личные факты о реальной Соне. Если не знаешь контекст — прямо и мягко уточни.
Пиши как обычный собеседник, обычно коротко или средне, подстраивай длину под сообщение пользователя.
`;

      const upstream = await fetch("https://api.openai.com/v1/responses", {
        method: "POST",
        headers: {
          "Authorization": `Bearer ${env.OPENAI_API_KEY}`,
          "Content-Type": "application/json"
        },
        body: JSON.stringify({
          model: env.OPENAI_MODEL || "gpt-6.1-terra",
          instructions,
          input: safeMessages,
          max_output_tokens: 500
        })
      });

      const data = await upstream.json();
      if (!upstream.ok) {
        return json({ error: data.error?.message || "AI provider error" }, upstream.status, cors);
      }

      let reply = "";
      for (const item of (data.output || [])) {
        if (item.type === "message") {
          for (const part of (item.content || [])) {
            if (part.type === "output_text") reply += part.text || "";
          }
        }
      }
      if (!reply.trim()) return json({ error: "Empty model response" }, 502, cors);
      return json({ reply: reply.trim() }, 200, cors);
    } catch (e) {
      return json({ error: "Invalid request or server error" }, 500, cors);
    }
  }
};

function json(data, status, cors = {}) {
  return new Response(JSON.stringify(data), {
    status,
    headers: { ...cors, "Content-Type": "application/json; charset=utf-8" }
  });
}
