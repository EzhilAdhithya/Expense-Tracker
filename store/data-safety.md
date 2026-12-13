# Play Console: Data safety answers

These match what the app does today. If you add analytics, ads, crash reporting or new sign-in methods, update them.

## Data collection and security
- Does your app collect or share any of the required user data types? **Yes** (only when the user signs in)
- Is all of the user data collected by your app encrypted in transit? **Yes**
- Do you provide a way for users to request that their data is deleted? **Yes**
  - In-app: Account, Delete account
  - Web link for deletion requests: use your privacy policy URL (it has a "Deleting your data" section)

## Data types (all collected only when signed in)
| Type | Collected | Shared | Optional | Purpose |
|---|---|---|---|---|
| Personal info: Email address | Yes | No | Yes | Account management |
| Personal info: User IDs | Yes | No | Yes | Account management |
| Financial info: Other financial info (entries, goals, budgets) | Yes | No | Yes | App functionality |

Not collected: location, contacts, photos, files, device identifiers, advertising ID, health, messages, audio, web history.

Notes:
- Data that stays only on the phone (not signed in) is not "collected" for this form.
- Google Firebase acts as a service provider; this is not "sharing" in Play's definition.

## App content forms
- Ads: **No**
- Target audience: **18 and over** (simplest; avoids the Families policy)
- Content rating questionnaire: answer **No** to violence, sexual content, language, gambling, drugs, and user-generated content shared with others. Expect a rating suitable for everyone.
- Financial features: the app only tracks the user's own entries. It does not offer loans, payments, investments or banking. Choose the option that says it has no financial features that handle money.
- News app, government app, health app: **No**
- Permissions to be ready to explain: notifications (daily reminder), internet (optional sync).
