# Meal Trader

CS 4720 Fall 2026 Final Project

Students with spare meal swipes connect with students who need one.
Users can browse other students, request a swipe, and the donor accepts or declines.

## Team
**Jason Lu (jbz2et)**
- Firebase Authentication: email/password login, sign up, forgot password, Google sign-in, friendly error messages
- Profile setup and Profile tab (name, year, available to donate, share availability)
- Home screen (available donors, recent chats)
- Browse screen with live data, search, chat previews, and Add Friend
- In-app messaging between users with realtime updates and timestamps
- Settings with DataStore (theme, available-only filter, sort) and sign out confirmation
- Bottom navigation, dark mode contrast, state saved across rotation and process death
- Fixes to the Friends and Requests screens (search results, cancel button, rotation)

**Abel Saberhagen (eug8xn)**
- Project and Firebase setup, including Google sign-in configuration
- Meal requests: request a swipe, accept or decline, request history (Requests tab)
- Friends collection in Firestore and Friends screen
- Exchange collection in Firestore and Requests Screen
- Navy theme colors and dark theme
- User interface design of Friends and Request screens
- Search/user lookup feature in Friends and Request screens
- Online blog page through GitHub pages

## Tech
Kotlin, Jetpack Compose, Navigation Compose, ViewModel + StateFlow, SavedStateHandle, Firebase Authentication (email/password and Google via Credential Manager), Cloud Firestore with realtime listeners, Preferences DataStore

## Screens
- **Login:** email/password sign in and sign up, Google sign-in, forgot password
- **Profile setup:** required on first login (first name, last name, year)
- **Home:** greeting, who is available to donate, recent chats
- **Browse:** every other user, live, with search, chat previews, and Add Friend
- **Friends:** your friends, plus search to add new ones
- **Requests:** request a meal swipe, accept or decline requests sent to you, cancel your own
- **Chat:** realtime one-on-one messaging
- **Profile:** edit your info, toggle available to donate, share your availability
- **Settings** (gear on Profile): theme, available-only filter, sort, sign out

## Screenshots
| Home | Browse | Friends | Requests |
|---|---|---|---|
| ![Home Page](images/home_page.png) | ![Browse Page](images/browse_page.png) | ![Friends Page](images/friends_page.png) | ![Requests Page](images/requests_page.png) |

| Make a Request | Pending Request | Profile | Dark Mode |
|---|---|---|---|
| ![Make Request](images/make_request.png) | ![Pending Request](images/pending_request.png) | ![Profile Page](images/profile_page.png) | ![Dark Mode](images/darkmode.png) |

## Firestore data model
- `users/{uid}`: uid, email, computingId, firstName, lastName, year, availableToDonate
- `chats/{uid1_uid2}`: participants, lastMessage, lastSenderId, updatedAt
- `chats/{chatId}/messages/{msgId}`: senderId, text, sentAt
- `friends/{uid}/items/{friendUid}`: uid, addedAt
- `exchanges/{id}`: requesterId, donorId, participants, status, note, createdAt, respondedAt

## Firestore security rules
Full rules are in [`firestore.rules`](firestore.rules).

![Firestore Security Rules](images/firestore_rules.png)

## Optional features (65 XP)

### Complete
- In-app messaging (25)
- 3+ user settings with DataStore (15)
- Share into other apps (15)
- Google sign-in (10)

## AI usage
AI was used for the following:
- Creating Firestore security rules
- Help with Google sign-in through Credential Manager in Firestore
- Styling and implementing user interfaces designed by us
- Debugging and finding and fixing bugs in the Friends and Requests screens (search results, cancel button, state lost on rotation)
- Adding images, labels, headers in README.md and index.md files
- Giving steps to creating an APK
