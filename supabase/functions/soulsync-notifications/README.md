# N&A Supabase Edge Function Notifications

This Edge Function sends FCM notifications while the Android app is backgrounded or fully closed.

## Required Supabase Secrets

Create these in Supabase:

```bash
supabase secrets set FIREBASE_PROJECT_ID="your-firebase-project-id"
supabase secrets set FIREBASE_CLIENT_EMAIL="firebase-adminsdk-xxxxx@your-project.iam.gserviceaccount.com"
supabase secrets set FIREBASE_PRIVATE_KEY="-----BEGIN PRIVATE KEY-----\n...\n-----END PRIVATE KEY-----\n"
supabase secrets set FIREBASE_DATABASE_URL="https://your-project-default-rtdb.firebaseio.com"
```

Important: keep `\n` escaped in `FIREBASE_PRIVATE_KEY` when setting it from terminal.

## Firebase Service Account Setup

1. Open Firebase Console.
2. Go to Project Settings.
3. Open Service accounts.
4. Click Generate new private key.
5. Download the JSON file.
6. Use:
   - `project_id` as `FIREBASE_PROJECT_ID`
   - `client_email` as `FIREBASE_CLIENT_EMAIL`
   - `private_key` as `FIREBASE_PRIVATE_KEY`
7. Do not commit the JSON file to GitHub.

The service account must have permission to send Firebase Cloud Messaging messages.

## Deploy Steps

From the project root:

```bash
supabase login
supabase link --project-ref YOUR_SUPABASE_PROJECT_REF
supabase functions deploy soulsync-notifications --no-verify-jwt
```

Use `--no-verify-jwt` if the Android app will call the function directly without Supabase Auth.

## Test With Curl

```bash
curl -X POST "https://YOUR_SUPABASE_PROJECT_REF.functions.supabase.co/soulsync-notifications" \
  -H "Content-Type: application/json" \
  -d '{"type":"new_message","roomId":"soulsync_nav_anu","sender":"Nav"}'
```

## Android Integration

Call the function after Firebase writes succeed:

- New chat message:

```json
{
  "type": "new_message",
  "roomId": "YOUR_ROOM_ID",
  "sender": "Nav"
}
```

- Memory added/updated/deleted:

```json
{
  "type": "memory_update",
  "roomId": "YOUR_ROOM_ID",
  "sender": "Anu",
  "action": "updated"
}
```

- Waiting For You:

```json
{
  "type": "waiting_for_you",
  "roomId": "YOUR_ROOM_ID",
  "sender": "Nav",
  "recipient": "Anu"
}
```

The function reads recipient FCM tokens from:

```text
rooms/{roomId}/fcmTokens/{deviceId}
```

Expected token shape:

```json
{
  "user": "Anu",
  "token": "FCM_TOKEN",
  "updatedAt": 1234567890
}
```

## Notification Types

- `new_message` opens Chat from Android notification data type `chat`.
- `memory_update` opens Memories from Android notification data type `memories`.
- `waiting_for_you` opens Chat from Android notification data type `chat`.
