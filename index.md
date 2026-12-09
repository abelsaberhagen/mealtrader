# Meal Trader Timeline

## Initial Pitch - 10/27/2026
Preceding and during the initial pitch, we drafted the initial idea. A common problem that we found many students having is that they run out of meal exchanges and need to borrow from a friend. They often have to get a friend to use a meal exchange on them through inefficiently texting them. Moreover, many students have left over dining dollars or meal swipes that get left unused leading to wasted money. This process would be much easier if you could transfer meal exchanges from one account to another in the click of a button. 

Here are our initial pitch slides: https://docs.google.com/presentation/d/1napXMBhvX3SVI4Az6leu1r3QbQKb91hHX8zmSlz6B20/edit?usp=sharing

## Show and Tell 1 - 11/09/2026
We decided that we liked our slides from our initial pitch and wanted to continue to use them to represent our wireframes. We felt that the slides were very minimalistic which was by design since we wanted to eliminate the friction of requesting a meal exchange as much as possible.

For show and tell 1, we were tasked with sketching our Firestore collections:

![Initial Firestore Structure](images/initial_firestore_datastructure.png)
*Initial Firestore Structure*

The idea is that each user is stored as a collection and is comprised of several fields and subcollections. For example, "userID", "username", and "password" are all fields of strings, while "Friends" and "History" are subcollections that contains the users's friends list and history of interactions. The "Friends" subcollection has a field consisting of a list of userIds, while the "History" subcollection contains information about the userId of the requester, donor, status of the request, as well as the date and time of the request. The security rule plan for the collections were simply that only userIds who belong to each interaction of requesting/donating can see the interaction on their screen.  

## Show and Tell 2 - 11/19/2026
After show and tell 1 and before show and tell 2, we began to implement our ideas using Kotlin Jetpack Compose. We began by adding the Friends feature and Friends collection in Firestore because we figured it would be easier than the Meal Exchange request feature, as the Meal Exchange request feature essentially uses the same methodology as the Friends feature when it comes to implementing the Firestore. The only difference is that the Meal Exchange request feature has slightly more complicated UI. We also implemented many of the pages including optional user features through DataStore, and made a final decision on the optional features we wanted to include in the project.

We updated our firestore collections structure. Initially everything was stored under each user, but now Friends, and Exchanges are their own collection separate from users. We also added Chats as a collection. This change was made to simply handle more data, as under the old structure the same data for meal exchange requests would be stored under two different users, meaning the data would be in two places at once.

![New Firestore Structure](images/new_firestore.png)
*New Firestore Structure*

On this day we also finalized the optional features we wanted to use. We settled on in-app messaging between users (25 XP), 3+ meaningful user settings persisted locally (DataStore) (15 XP), and Google sign-in as an additional auth option (10 XP). We tried using an external API but were unable to. Given the nature and use case of our app we decided these three features best suited our app.

We also strayed away from our initial wireframe slightly. Our initial wireframe had specific "back" and "forward" buttons to go from page to page, but we realized that this was restricting our users so we decided to include a bar at the bottom of the page where the user can navigate to any other page. 

![Bottom Bar of Screen](images/bottom_bar.png)
*Bottom Bar of Screen*

Note at this stage we had not implemented the Request page, this picture is taken from Demo Day.

## Demo Day - 12/08/2026
Between Show and Tell 2 and Demo Day we wrapped up designing the features and put our primary focus into implementing the features and polishing our app. This was also the day we added Google authentication and the meal exchange request page, which is the focal point of the app. With the meal exchange request page came the ability to request meal exchanges from one user to accepting/declining the requests from another user. This multi-person interaction had not previously been implemented and was done so by connecting the Firestore to the appropriate repositories and viewmodels. 

| Home Page | Browse Page | Friends Page | Requests Page |
|---|---|---|---|
| ![Home Page](images/home_page.png) | ![Browse Page](images/browse_page.png) | ![Friends Page](images/friends_page.png) | ![Requests Page](images/requests_page.png) |

| Page that appears after clicking Make Request | Pending Request of alternate user | Profile Page | Dark Mode |
|---|---|---|---|
| ![Page that appears after clicking Make Request](images/make_request.png) | ![Pending Request of alternate user](images/pending_request.png) | ![Profile Page](images/profile_page.png) | ![Dark Mode](images/darkmode.png) |

Potential additions that could be made to the app include using some sort of API involved with UVA or Grubhub to get student dining information. This would be very ideal for our project in terms of being able to recommend locations that a user may keep coming back to, and to be able to digitally transfer real meal exchanges/swipes. 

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