# GraphQL Mutations

All examples target `http://localhost:8080/graphql` (POST, `Content-Type: application/json`).

---

## `addArticle` — create a new article

Arguments:

| Argument     | Type        | Required | Description                             |
|--------------|-------------|----------|-----------------------------------------|
| `title`      | `String`    | ✅        | Article title                           |
| `content`    | `String`    | ✅        | Article body                            |
| `subjectId`  | `Int`       | ✅        | ID of the subject                       |
| `complexity` | `String`    | ✅        | `SIMPLE` \| `INTERMEDIATE` \| `COMPLEX` |
| `tags`       | `[String!]` | ❌        | Optional article tags                   |
| `references` | `[String!]` | ❌        | Optional list of DOI references         |

```graphql
mutation AddArticle($title: String!, $content: String!, $subjectId: Int!, $complexity: String!, $tags: [String!], $references: [String!]) {
  addArticle(title: $title, content: $content, subjectId: $subjectId, complexity: $complexity, tags: $tags, references: $references) {
    id
    title
    content
    datePosted
    complexity
    subject {
      id
      name
    }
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
  "subjectId": 1,
  "complexity": "SIMPLE",
  "tags": ["calculus", "basics"],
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
      "subject": { "id": "1", "name": "Mathematics" },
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

## `editArticle` — update an existing article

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
    subject {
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

**Response**
```json
{
  "data": {
    "editArticle": {
      "id": "article-uuid",
      "title": "Updated Title",
      "content": "Updated content...",
      "complexity": "INTERMEDIATE",
      "datePosted": "2026-03-07T10:00:00",
      "author": { "id": "user-uuid", "name": "Jane Doe" },
      "subject": { "id": "1", "name": "Mathematics" },
      "rating": { "positive": 12, "negative": 2 },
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

## `deleteArticle` — delete an article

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

## `rateArticle` — upvote or downvote an article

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

## `addComment` — add a comment to an article

Arguments:

| Argument          | Type     | Required |
|-------------------|----------|----------|
| `articleId`       | `ID`     | ✅        |
| `content`         | `String` | ✅        |
| `parentCommentId` | `Int`    | ❌        | ID of the parent comment for replies |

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

**Response** — returns the created `Comment`
```json
{
  "data": {
    "addComment": {
      "id": "42",
      "content": "Great article!",
      "datePosted": "2026-03-07T09:00:00",
      "editedAt": null,
      "parentComment": { "id": "41" },
      "user": { "id": "user-uuid", "name": "Jane Doe", "role": "STUDENT" },
      "rating": { "positive": 0, "negative": 0 }
    }
  }
}
```

---

## `editComment` — edit a comment's content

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

**Response**
```json
{
  "data": {
    "editComment": {
      "id": "42",
      "content": "Updated comment text.",
      "datePosted": "2026-03-07T09:00:00",
      "editedAt": "2026-03-07T12:30:00",
      "user": { "id": "user-uuid", "name": "Jane Doe", "role": "STUDENT" },
      "rating": { "positive": 3, "negative": 0 }
    }
  }
}
```

---

## `deleteComment` — delete a comment

Arguments:

| Argument    | Type | Required |
|-------------|------|----------|
| `commentId` | `ID` | ✅        |

```graphql
mutation DeleteComment($commentId: ID!) {
  deleteComment(commentId: $commentId)
}
```

**Variables**
```json
{ "commentId": "42" }
```

**Response**
```json
{ "data": { "deleteComment": true } }
```

---

## `rateComment` — upvote or downvote a comment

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

## `uploadAssetMetadata` — register asset metadata for an article

> Use this **after** uploading the binary file via `POST /api/v1/articles/assets` to link the stored asset to an article.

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

