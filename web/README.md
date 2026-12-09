# Peek n Act: web app

The main version of Peek n Act. It's a single self-contained file: open `index.html` in any modern browser (Chrome, Edge, Safari, Firefox). It needs internet only for the fonts and the AI.

## Core
- A notification shade with 21 demo notifications from 17 kinds of app: Mail, Messages, Clock, Calendar, Parcel, Social, Bank, Pay, Rides, Food, Team chat, Phone, Smart home, Shop, News, Health, Airline
- Tap opens a simulated app. Long-press, right-click or ⋯ opens the Peek card, which shows the full item and your actions for that app.
- Undo on every action. Smart chips for dates, addresses, codes, links and tracking numbers.
- Triage Deck ("Peek all"): swipe right for your top action, left to skip
- Customize: what tap and long-press do (Peek card, top action or radial menu), the undo window, and the order and visibility of each app's actions
- Study mode: 4 conditions, a balanced Latin square, trap items, a results table and CSV copy

## AI
- **AI Brief:** a summary of every notification, priority buckets (Now, Today, Later, Noise), a reason and one suggested action per notification, sort by priority, "Clear noise" with Undo, and "Ask" questions about your notifications
- **Autopilot:** rules in plain English. Each rule is set to *Ask first* (shows a suggestion to approve) or *Automatic* (acts at once and logs it with Undo).
- **Write with AI:** context-aware reply drafts in the Peek card
- **Test notifications:** the bell-plus button lets you write any notification, and "Simulate incoming" sends realistic ones

## AI engines (AI & Autopilot screen → AI engine)
- **Claude:** works automatically when the page is opened as the claude.ai artifact. It uses the viewer's Claude plan and asks once.
- **Gemini:** paste a free API key from https://aistudio.google.com. The model defaults to `gemini-3.5-flash-lite`. This only works when you open the HTML file directly or host it, because inside claude.ai the page can't call outside servers.
- **On-device rules:** the offline fallback, always available

Settings, rules, the Gemini key and study results are stored in the browser's localStorage only.
