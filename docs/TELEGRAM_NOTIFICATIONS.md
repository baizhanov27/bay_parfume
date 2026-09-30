# Telegram notifications for administrators

Operational notifications (shift opening/closing, expenses, low stock and registration requests)
are addressed to every user whose current role is `ADMIN`, status is `ACTIVE`, and
`telegramChatId` is present. Recipients are resolved for each new notification.

Registration through the bot stores the chat ID on the user when an administrator
approves the request. A new administrator joins the recipient list after setting
their password and becoming active. An active trader promoted to `ADMIN` joins
automatically; demotion or disabling excludes them from new notifications.
Existing active administrators with a stored chat ID also join automatically after deployment.
No bot restart or manual chat ID configuration is needed for these changes.

`TELEGRAM_ADMIN_CHAT_IDS` remains a legacy recipient list for bootstrap accounts or
operational chats without a linked application user. If a configured chat belongs
to application users, at least one must be an active administrator to receive
administrator notifications. Duplicate chat IDs receive one copy per notification.
Unlinked configured chats continue receiving notifications independently of roles;
remove obsolete entries from deployment configuration.

An account created outside Telegram needs a verified Telegram link before it can
join automatically. The bot must be available to the recipient (not blocked).
Messages already queued before a role/status change may still be delivered;
the change applies to newly created notifications.

These rules select recipients; they do not send a separate announcement when a
role changes and do not replay historical notifications.
