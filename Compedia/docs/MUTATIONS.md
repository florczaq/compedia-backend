# GraphQL Mutations & REST Endpoints

GraphQL mutations target `http://localhost:8080/graphql` (POST, `Content-Type: application/json`).

Endpoints marked **🔒 Auth required** need a valid JWT access token in the `Authorization: Bearer <token>` header.

---

## Authentication (REST)

### `POST /auth/register` — register a new user

**Request body**
```json
{
  "email": "jane@example.com",
  "password": "s3cr3t",
  "name": "Jane Doe"
}
```

**Response** — returns access and refresh tokens
```json
{
  "accessToken": "eyJ...",
  "refreshToken": "eyJ..."
}
```

The account starts as `USER` with `emailVerified: false`, and a confirmation link
(`{frontend.base-url}/confirm-email/{actionId}`, valid 24 h) is emailed. The role from the email domain is granted by
`confirmEmail`. If the email can't be sent the account is still created; use `resendConfirmationEmail`.

---

### `POST /auth/login` — login

**Request body**
```json
{
  "email": "jane@example.com",
  "password": "s3cr3t"
}
```

**Response**
```json
{
  "accessToken": "eyJ...",
  "refreshToken": "eyJ..."
}
```

---

### `POST /auth/refresh` — refresh the access token

**Request body**
```json
{ "refreshToken": "eyJ..." }
```

**Response**
```json
{
  "accessToken": "eyJ...",
  "refreshToken": "eyJ..."
}
```

> `GET /auth/refresh?t=<refreshToken>` still works but is **deprecated**: the token ends up in access logs.

---

### `POST /auth/logout` — invalidate a refresh token

**Request body**
```json
{ "refreshToken": "eyJ..." }
```

---

## Articles

### `addArticle` — create a new article 🔒 Auth required

Arguments:

| Argument     | Type        | Required | Description                             |
|--------------|-------------|----------|-----------------------------------------|
| `title`      | `String`    | ✅        | Article title                           |
| `content`    | `String`    | ✅        | Article body                            |
| `complexity` | `String`    | ✅        | `SIMPLE` \| `INTERMEDIATE` \| `COMPLEX` |
| `references` | `[String!]` | ❌        | Optional list of DOI references         |

```graphql
mutation AddArticle($title: String!, $content: String!, $complexity: String!, $references: [String!]) {
  addArticle(title: $title, content: $content, complexity: $complexity, references: $references) {
    id
    title
    content
    datePosted
    complexity
    author {
      id
      name
      email
      role
    }
    rating {
      positive
      negative
    }
    myVote
    tags
    references {
      doi
      title
      authors
      description
      url
    }
  }
}
```

**Variables**
```json
{
  "title": "Introduction to Calculus",
  "content": "Calculus is the branch of mathematics...",
  "complexity": "SIMPLE",
  "references": ["10.30657/pea.2025.31.37"]
}
```

**Response** — returns the newly created `Article`
```json
{
  "data": {
    "addArticle": {
      "id": "new-article-uuid",
      "title": "Introduction to Calculus",
      "content": "Calculus is the branch of mathematics...",
      "datePosted": "2026-03-09T10:00:00",
      "complexity": "SIMPLE",
      "author": { "id": "user-uuid", "name": "Jane Doe", "email": "jane@example.com", "role": "PROFESSOR" },
      "rating": { "positive": 0, "negative": 0 },
      "tags": ["calculus", "basics"],
      "references": [
        {
          "doi": "10.30657/pea.2025.31.37",
          "title": "Comparative analysis of boiling heat transfer on surfaces modified with thermal and mechanical techniques",
          "authors": ["Łukasz J. Orman", "Norbert Radek", "Stanislav Honus", "Jacek Pietraszek"],
          "description": "Microstructural coatings enable large heat fluxes to be exchanged during nucleate boiling...",
          "url": "https://reference-global.com/article/10.30657/pea.2025.31.37"
        }
      ]
    }
  }
}
```

---

### `editArticle` — update an existing article 🔒 Auth required

Arguments:

| Argument     | Type        | Required | Description                             |
|--------------|-------------|----------|-----------------------------------------|
| `articleId`  | `ID`        | ✅        | ID of the article to edit               |
| `title`      | `String`    | ❌        | New title                               |
| `content`    | `String`    | ❌        | New body content                        |
| `complexity` | `String`    | ❌        | `SIMPLE` \| `INTERMEDIATE` \| `COMPLEX` |
| `references` | `[String!]` | ❌        | Updated DOI references                  |

```graphql
mutation EditArticle($articleId: ID!, $title: String, $content: String, $complexity: String, $references: [String!]) {
  editArticle(articleId: $articleId, title: $title, content: $content, complexity: $complexity, references: $references) {
    id
    title
    content
    complexity
    datePosted
    author {
      id
      name
    }
    rating {
      positive
      negative
    }
    references {
      doi
      title
      authors
      description
      url
    }
  }
}
```

**Variables**
```json
{
  "articleId": "article-uuid",
  "title": "Updated Title",
  "content": "Updated content...",
  "complexity": "INTERMEDIATE",
  "references": ["10.30657/pea.2025.31.37"]
}
```

---

### `generateArticleTags` — generate the tags of an article with Ollama 🔒 Auth required

Author only. Reads the title and the beginning of the article and asks Ollama for 3 to 4 general tags: the field of study first (for example `medicine`, `mathematics`), then one or two subfields or main topics (`oncology`, `calculus`), so that the tags alone show what the article is about. Tags are always in English, lower case, whatever the language of the article; the frontend translates them. The tags that other articles already have are sent along, and the model is told to reuse them whenever they fit, so the set of tags stays small. At most two tags that no other article has are added (for example a missing field and a missing topic). Calling it again replaces the current tags with new ones generated from the current content. If Ollama is unavailable, or returns nothing usable, the current tags stay as they are and the call fails with `extensions.code` `TAGS_UNAVAILABLE`.

The call waits for Ollama, so it can take from a few seconds to a minute or more.

Arguments:

| Argument    | Type | Required |
|-------------|------|----------|
| `articleId` | `ID` | ✅        |

```graphql
mutation GenerateArticleTags($articleId: ID!) {
  generateArticleTags(articleId: $articleId) {
    id
    tags
  }
}
```

**Response**
```json
{ "data": { "generateArticleTags": { "id": "article-id", "tags": ["cancer", "probiotics"] } } }
```

---

### `deleteArticle` — delete an article 🔒 Auth required

Arguments:

| Argument    | Type | Required |
|-------------|------|----------|
| `articleId` | `ID` | ✅        |

```graphql
mutation DeleteArticle($articleId: ID!) {
  deleteArticle(articleId: $articleId)
}
```

**Variables**
```json
{ "articleId": "article-uuid" }
```

**Response**
```json
{ "data": { "deleteArticle": true } }
```

---

### `rateArticle` — upvote or downvote an article 🔒 Auth required

Voting again replaces your previous vote.

Arguments:

| Argument    | Type      | Required | Description                         |
|-------------|-----------|----------|-------------------------------------|
| `articleId` | `ID`      | ✅        |                                     |
| `positive`  | `Boolean` | ✅        | `true` = upvote, `false` = downvote |

```graphql
mutation RateArticle($articleId: ID!, $positive: Boolean!) {
  rateArticle(articleId: $articleId, positive: $positive)
}
```

**Variables**
```json
{
  "articleId": "article-uuid",
  "positive": true
}
```

**Response** — returns a status message string
```json
{ "data": { "rateArticle": "Rating added" } }
```

---

### `unrateArticle` — remove your vote from an article 🔒 Auth required

Arguments:

| Argument    | Type | Required |
|-------------|------|----------|
| `articleId` | `ID` | ✅        |

```graphql
mutation UnrateArticle($articleId: ID!) {
  unrateArticle(articleId: $articleId)
}
```

**Variables**
```json
{ "articleId": "article-uuid" }
```

**Response** — returns a status message string

---

## Comments

### `addComment` — add a comment to an article 🔒 Auth required

Arguments:

| Argument          | Type     | Required | Description                             |
|-------------------|----------|----------|-----------------------------------------|
| `articleId`       | `ID`     | ✅        |                                         |
| `content`         | `String` | ✅        |                                         |
| `parentCommentId` | `Int`    | ❌        | ID of the parent comment for replies    |

```graphql
mutation AddComment($articleId: ID!, $content: String!, $parentCommentId: Int) {
  addComment(articleId: $articleId, content: $content, parentCommentId: $parentCommentId) {
    id
    content
    datePosted
    editedAt
    parentComment {
      id
    }
    user {
      id
      name
      role
    }
    rating {
      positive
      negative
    }
    myVote
  }
}
```

**Variables**
```json
{
  "articleId": "article-uuid",
  "content": "Great article!",
  "parentCommentId": 42
}
```

---

### `editComment` — edit a comment's content 🔒 Auth required

Arguments:

| Argument     | Type     | Required |
|--------------|----------|----------|
| `commentId`  | `Int`    | ✅        |
| `newContent` | `String` | ✅        |

```graphql
mutation EditComment($commentId: Int!, $newContent: String!) {
  editComment(commentId: $commentId, newContent: $newContent) {
    id
    content
    datePosted
    editedAt
    user {
      id
      name
      role
    }
    rating {
      positive
      negative
    }
  }
}
```

**Variables**
```json
{
  "commentId": 42,
  "newContent": "Updated comment text."
}
```

---

### `deleteComment` — delete a comment 🔒 Auth required

Arguments:

| Argument    | Type  | Required |
|-------------|-------|----------|
| `commentId` | `Int` | ✅        |

```graphql
mutation DeleteComment($commentId: Int!) {
  deleteComment(commentId: $commentId)
}
```

**Variables**
```json
{ "commentId": 42 }
```

**Response**
```json
{ "data": { "deleteComment": true } }
```

---

### `rateComment` — upvote or downvote a comment 🔒 Auth required

Arguments:

| Argument    | Type      | Required | Description                         |
|-------------|-----------|----------|-------------------------------------|
| `commentId` | `Int`     | ✅        |                                     |
| `positive`  | `Boolean` | ✅        | `true` = upvote, `false` = downvote |

```graphql
mutation RateComment($commentId: Int!, $positive: Boolean!) {
  rateComment(commentId: $commentId, positive: $positive)
}
```

**Variables**
```json
{
  "commentId": 42,
  "positive": false
}
```

**Response** — returns the new total positive rating count
```json
{ "data": { "rateComment": 7 } }
```

---

### `unrateComment` — remove your vote from a comment 🔒 Auth required

Arguments:

| Argument    | Type  | Required |
|-------------|-------|----------|
| `commentId` | `Int` | ✅        |

```graphql
mutation UnrateComment($commentId: Int!) {
  unrateComment(commentId: $commentId)
}
```

**Variables**
```json
{ "commentId": 42 }
```

**Response** — returns the new total positive rating count
```json
{ "data": { "unrateComment": 6 } }
```

---

## User Management

### `changeUsersName` — change the authenticated user's display name 🔒 Auth required

Arguments:

| Argument | Type     | Required |
|----------|----------|----------|
| `name`   | `String` | ✅        |

```graphql
mutation ChangeUsersName($name: String!) {
  changeUsersName(name: $name) {
    id
    name
    email
    role
  }
}
```

**Variables**
```json
{ "name": "New Name" }
```

**Response** — returns the updated `User`
```json
{
  "data": {
    "changeUsersName": {
      "id": "user-uuid",
      "name": "New Name",
      "email": "jane@example.com",
      "role": "PROFESSOR"
    }
  }
}
```

---

### `changeUsersEmail` — confirm an email change using an action request

Must be preceded by the `requestUsersEmailChange` query which sends a verification link containing the `actionId`.

Arguments:

| Argument   | Type     | Required |
|------------|----------|----------|
| `email`    | `String` | ❌        | New email address |
| `actionId` | `String` | ✅        | ID from the verification link |

```graphql
mutation ChangeUsersEmail($email: String, $actionId: String!) {
  changeUsersEmail(email: $email, actionId: $actionId) {
    id
    name
    email
    role
  }
}
```

**Variables**
```json
{
  "email": "new@example.com",
  "actionId": "action-uuid"
}
```

---

### `changeUsersPassword` — confirm a password reset using an action request

Must be preceded by the `requestUsersPasswordChange` query which sends a verification link containing the `actionId`.

Arguments:

| Argument   | Type     | Required |
|------------|----------|----------|
| `password` | `String` | ✅        | New password |
| `actionId` | `String` | ✅        | ID from the verification link |

```graphql
mutation ChangeUsersPassword($password: String!, $actionId: String!) {
  changeUsersPassword(password: $password, actionId: $actionId) {
    id
    name
    email
    role
  }
}
```

**Variables**
```json
{
  "password": "newS3cr3t",
  "actionId": "action-uuid"
}
```

---

### `confirmEmail` — confirm the email address given on registration

Uses the `actionId` from the link emailed on registration. Sets `emailVerified` to `true` and, for a `USER`, grants the
role from the email domain (`STUDENT` / `PROFESSOR`). Call `POST /auth/refresh` afterwards to get tokens with the new
role. Errors: `Invalid action id. Request doesn't exist`, `Request has expired`.

```graphql
mutation ConfirmEmail($actionId: String!) {
  confirmEmail(actionId: $actionId) {
    id
    email
    role
    emailVerified
  }
}
```

---

### `resendConfirmationEmail` — send a new confirmation link 🔒 Auth required

Replaces any earlier link. At most once every 5 minutes.

| `errorCode`                  | Message                                                                                          |
|------------------------------|--------------------------------------------------------------------------------------------------|
| `EMAIL_ALREADY_CONFIRMED`    | Email is already confirmed.                                                                      |
| `CONFIRMATION_RECENTLY_SENT` | A confirmation email was sent recently. Please wait a few minutes before requesting another one. |

```graphql
mutation {
  resendConfirmationEmail
}
```

---

## Follows & Notifications

### `followUser` / `unfollowUser` — follow or unfollow a user 🔒 Auth required

Both are idempotent. Following yourself fails with `CANNOT_FOLLOW_SELF`; an unknown user returns `404`.

```graphql
mutation {
  followUser(userId: "user-uuid")
}
```

**Response**
```json
{ "data": { "followUser": true } }
```

### `followTag` / `unfollowTag` — follow or unfollow a tag 🔒 Auth required

Both are idempotent. The tag is trimmed and lowercased, 1–30 characters; otherwise it fails with `INVALID_TAG`. The tag does not have to exist on any article yet.

```graphql
mutation {
  followTag(tag: "Nutrition")
}
```

**Response**
```json
{ "data": { "followTag": true } }
```

### `markNotificationRead` — mark one notification as read 🔒 Auth required

Returns `403` if the notification belongs to another user.

```graphql
mutation {
  markNotificationRead(id: 12)
}
```

### `markAllNotificationsRead` — mark all your notifications as read 🔒 Auth required

Returns the number of notifications that were unread.

```graphql
mutation {
  markAllNotificationsRead
}
```

---

## Assets (REST)

### `POST /api/v1/articles/assets` — upload an asset file

Upload a binary file (image) as `multipart/form-data`. Max size: **50 MB**. Returns the assigned asset ID.

After uploading, register the asset with the article using the `uploadAssetMetadata` mutation below.

---

### `GET /api/v1/articles/assets/{assetId}` — retrieve an asset

Returns the raw image bytes (`image/png`, `image/jpeg`, or `image/gif`).

---

### `uploadAssetMetadata` — link an uploaded asset to an article

> Use this **after** uploading via `POST /api/v1/articles/assets`.

Arguments:

| Argument    | Type     | Required | Description                                   |
|-------------|----------|----------|-----------------------------------------------|
| `id`        | `String` | ✅        | Asset ID returned by the REST upload endpoint |
| `name`      | `String` | ✅        | Display name of the asset file                |
| `articleId` | `String` | ✅        | ID of the article this asset belongs to       |

```graphql
mutation UploadAssetMetadata($id: String!, $name: String!, $articleId: String!) {
  uploadAssetMetadata(id: $id, name: $name, articleId: $articleId)
}
```

**Variables**
```json
{
  "id": "asset-uuid",
  "name": "diagram.png",
  "articleId": "article-uuid"
}
```

**Response** — returns the asset ID
```json
{ "data": { "uploadAssetMetadata": "asset-uuid" } }
```

---

### `editAssetMetadata` — rename an asset 🔒 Auth required

Arguments:

| Argument | Type     | Required | Description      |
|----------|----------|----------|------------------|
| `id`     | `String` | ✅        | Asset ID         |
| `name`   | `String` | ✅        | New display name |

```graphql
mutation EditAssetMetadata($id: String!, $name: String!) {
  editAssetMetadata(id: $id, name: $name) {
    id
    name
    articleId
  }
}
```

**Variables**
```json
{
  "id": "asset-uuid",
  "name": "updated-diagram.png"
}
```

**Response**
```json
{
  "data": {
    "editAssetMetadata": {
      "id": "asset-uuid",
      "name": "updated-diagram.png",
      "articleId": "article-uuid"
    }
  }
}
```

---

## PDF Import (REST)

Import a PDF as an article. The text layer is used when present; scanned pages fall back to an Ollama vision model. Processing is asynchronous — submit the job and poll for its status.

### `POST /api/v1/articles/pdf-import` — submit a PDF import job 🔒 Auth required

Upload a PDF as `multipart/form-data`. Max size: **50 MB**. The file must be a valid PDF (verified by magic bytes).

| Field        | Type     | Required | Description                             |
|--------------|----------|----------|-----------------------------------------|
| `pdf`        | `file`   | ✅        | PDF file                                |
| `title`      | `String` | ✅        | Title for the created article           |
| `complexity` | `String` | ✅        | `SIMPLE` \| `INTERMEDIATE` \| `COMPLEX` |

**Response** — `202 Accepted`
```json
{ "jobId": "job-uuid" }
```

---

### `GET /api/v1/articles/pdf-import/{jobId}` — poll import status 🔒 Auth required

Only the user who submitted the job can poll it. Returns `403` for other users.

**Response**
```json
{
  "jobId": "job-uuid",
  "status": "DONE",
  "articleId": "article-uuid",
  "errorMessage": null
}
```

Possible `status` values: `PENDING` | `PROCESSING` | `DONE` | `FAILED`
