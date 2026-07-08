// Supabase Edge Function: soulsync-notifications
// Sends FCM push notifications for N&A using Firebase HTTP v1.
//
// Required secrets:
// - FIREBASE_PROJECT_ID
// - FIREBASE_CLIENT_EMAIL
// - FIREBASE_PRIVATE_KEY
// - FIREBASE_DATABASE_URL
//
// Request body examples:
// { "type": "new_message", "roomId": "soulsync_nav_anu", "sender": "Nav" }
// { "type": "memory_update", "roomId": "soulsync_nav_anu", "sender": "Anu", "action": "updated" }
// { "type": "waiting_for_you", "roomId": "soulsync_nav_anu", "sender": "Nav", "recipient": "Anu" }

import { serve } from "https://deno.land/std@0.224.0/http/server.ts";
import { create, getNumericDate } from "https://deno.land/x/djwt@v3.0.2/mod.ts";

type NotificationType = "new_message" | "memory_update" | "waiting_for_you";

type RequestBody = {
  type: NotificationType;
  roomId: string;
  sender?: "Nav" | "Anu";
  recipient?: "Nav" | "Anu";
  action?: "added" | "updated" | "deleted";
};

const FIREBASE_SCOPE = "https://www.googleapis.com/auth/firebase.messaging";

serve(async (req) => {
  if (req.method !== "POST") {
    return json({ error: "Method not allowed" }, 405);
  }

  try {
    const body = await req.json() as RequestBody;
    validateBody(body);

    const recipient = body.recipient ?? oppositeRole(body.sender!);
    const tokens = await getRecipientTokens(body.roomId, recipient);
    if (tokens.length === 0) {
      return json({ ok: true, sent: 0, reason: "No recipient FCM tokens found" });
    }

    const accessToken = await getFirebaseAccessToken();
    const payload = buildSoulSyncNotification(body, recipient);
    const results = await Promise.all(tokens.map((token) => sendFcm(accessToken, token, payload)));
    const sent = results.filter((result) => result.ok).length;

    return json({ ok: true, sent, attempted: tokens.length, results });
  } catch (error) {
    return json({ ok: false, error: error instanceof Error ? error.message : String(error) }, 500);
  }
});

function validateBody(body: RequestBody) {
  if (!body || !body.type || !body.roomId) throw new Error("type and roomId are required");
  if (!["new_message", "memory_update", "waiting_for_you"].includes(body.type)) {
    throw new Error("Invalid notification type");
  }
  if (body.sender && !["Nav", "Anu"].includes(body.sender)) throw new Error("Invalid sender");
  if (body.recipient && !["Nav", "Anu"].includes(body.recipient)) throw new Error("Invalid recipient");
  if (!body.recipient && !body.sender) throw new Error("sender is required when recipient is not provided");
}

function oppositeRole(role: "Nav" | "Anu"): "Nav" | "Anu" {
  return role === "Nav" ? "Anu" : "Nav";
}

function buildSoulSyncNotification(body: RequestBody, recipient: "Nav" | "Anu") {
  if (body.type === "new_message") {
    const sender = body.sender ?? oppositeRole(recipient);
    const title = `New Message From ${sender} ❤️`;
    const messageBody = sender === "Nav"
      ? "Nav se baat kar lo madam ji 💌"
      : "Anu ka message aaya hai, dekh lo na 😊";
    return {
      title,
      body: messageBody,
      data: { type: "chat", roomId: body.roomId, recipient, sender, title, body: messageBody },
    };
  }

  if (body.type === "memory_update") {
    const action = body.action ?? "updated";
    const sender = body.sender ?? oppositeRole(recipient);
    const title = `${sender} Added A Memory 📸❤️`;
    const messageBody = sender === "Nav"
      ? "New memory dekho na Anu ✨"
      : "New memory dekho na Nav ✨";
    return {
      title,
      body: messageBody,
      data: { type: "memories", roomId: body.roomId, recipient, sender, action, title, body: messageBody },
    };
  }

  const sender = body.sender ?? "Your partner";
  const title = `${sender} is waiting for you ❤️`;
  const messageBody = "Come back to chat";
  return {
    title,
    body: messageBody,
    data: { type: "chat", roomId: body.roomId, recipient, sender, title, body: messageBody },
  };
}

async function getRecipientTokens(roomId: string, recipient: "Nav" | "Anu") {
  const databaseUrl = requiredEnv("FIREBASE_DATABASE_URL").replace(/\/$/, "");
  const url = `${databaseUrl}/rooms/${encodeURIComponent(roomId)}/fcmTokens.json`;
  const response = await fetch(url);
  if (!response.ok) throw new Error(`Firebase token lookup failed: ${response.status}`);

  const data = await response.json() as Record<string, { user?: string; token?: string }> | null;
  if (!data) return [];

  return Object.values(data)
    .filter((entry) => entry.user === recipient && typeof entry.token === "string" && entry.token.length > 0)
    .map((entry) => entry.token!) as string[];
}

function buildNotification(body: RequestBody, recipient: "Nav" | "Anu") {
  if (body.type === "new_message") {
    const sender = body.sender ?? oppositeRole(recipient);
    return {
      title: `New Message From ${sender} ❤️`,
      body: sender === "Nav" ? "Nav se baat kar lo madam ji 💌" : "Anu ka message aaya hai, dekh lo na 😊",
      data: { type: "chat", roomId: body.roomId, recipient, sender },
    };
  }

  if (body.type === "memory_update") {
    const action = body.action ?? "updated";
    return {
      title: "Memory Updated ❤️",
      body: `A memory was ${action}`,
      data: { type: "memories", roomId: body.roomId, recipient, action },
    };
  }

  return {
    title: `${body.sender ?? "Your partner"} is waiting for you ❤️`,
    body: "Come back to chat",
    data: { type: "chat", roomId: body.roomId, recipient },
  };
}

async function sendFcm(accessToken: string, token: string, payload: { title: string; body: string; data: Record<string, string> }) {
  const projectId = requiredEnv("FIREBASE_PROJECT_ID");
  const response = await fetch(`https://fcm.googleapis.com/v1/projects/${projectId}/messages:send`, {
    method: "POST",
    headers: {
      "Authorization": `Bearer ${accessToken}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      message: {
        token,
        notification: {
          title: payload.title,
          body: payload.body,
        },
        data: payload.data,
        android: {
          priority: "HIGH",
          notification: {
            channel_id: "soulsync_notifications",
            sound: "default",
          },
        },
      },
    }),
  });

  const text = await response.text();
  return { ok: response.ok, status: response.status, response: text };
}

async function getFirebaseAccessToken() {
  const clientEmail = requiredEnv("FIREBASE_CLIENT_EMAIL");
  const privateKey = requiredEnv("FIREBASE_PRIVATE_KEY").replace(/\\n/g, "\n");
  const now = getNumericDate(0);
  const jwt = await create(
    { alg: "RS256", typ: "JWT" },
    {
      iss: clientEmail,
      scope: FIREBASE_SCOPE,
      aud: "https://oauth2.googleapis.com/token",
      iat: now,
      exp: getNumericDate(3600),
    },
    await importPrivateKey(privateKey),
  );

  const response = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion: jwt,
    }),
  });

  const data = await response.json();
  if (!response.ok) throw new Error(`OAuth token failed: ${JSON.stringify(data)}`);
  return data.access_token as string;
}

async function importPrivateKey(pem: string) {
  const base64 = pem
    .replace("-----BEGIN PRIVATE KEY-----", "")
    .replace("-----END PRIVATE KEY-----", "")
    .replace(/\s/g, "");
  const binary = Uint8Array.from(atob(base64), (char) => char.charCodeAt(0));
  return await crypto.subtle.importKey(
    "pkcs8",
    binary,
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"],
  );
}

function requiredEnv(name: string) {
  const value = Deno.env.get(name);
  if (!value) throw new Error(`Missing environment variable: ${name}`);
  return value;
}

function json(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}
