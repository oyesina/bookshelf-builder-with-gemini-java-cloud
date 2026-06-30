# Bookshelf Builder with Gemini, Java & BigQuery

<p align="center">
  <img src="https://avatars2.githubusercontent.com/u/2810941?v=3&s=96" alt="Google Cloud Platform logo" title="Google Cloud Platform" height="96" width="96"/>
</p>

Imagine having an AI-powered application that not only recommends the perfect read but also offers a concise summary based on your genre of choice, giving you a glimpse into the book's essence. This repository contains the lightweight backend component—a Java-based Google Cloud Function—to build this serverless system powered by **Gemini-Pro** and **BigQuery**.

---

## 🏗️ Architecture & Workflows

To help viewers understand how the entire ecosystem connects, here are the architectural diagrams and workflow processes of the application.

### 🌐 System Architecture

```mermaid
graph TD
    User([🌐 End User]) -->|1. Selects Genre / Requests Summary| CloudRun[🚀 User Interface: Cloud Run App]
    CloudRun -->|2. Queries| BQ[(📊 Book Database: BigQuery)]
    BQ -->|3. Triggers| BQ_Remote[🔗 BigQuery Remote Function]
    BQ_Remote -->|4. HTTP POST| CloudFunction[☕ AI Summarization Engine: Cloud Function]
    CloudFunction -->|5. Generates Summary| Gemini[🤖 Vertex AI: Gemini-Pro]
    Gemini -->|6. Return Text| CloudFunction
    CloudFunction -->|7. Return JSON Response| BQ_Remote
    BQ_Remote -->|8. SQL Result Set| BQ
    BQ -->|9. Render Results| CloudRun
    CloudRun -->|10. View Recommendations & Summaries| User

    style User fill:#f9f,stroke:#333,stroke-width:2px
    style CloudRun fill:#4285F4,stroke:#333,stroke-width:2px,color:#fff
    style BQ fill:#FBBC05,stroke:#333,stroke-width:2px,color:#000
    style BQ_Remote fill:#34A853,stroke:#333,stroke-width:2px,color:#fff
    style CloudFunction fill:#EA4335,stroke:#333,stroke-width:2px,color:#fff
    style Gemini fill:#8E24AA,stroke:#333,stroke-width:2px,color:#fff
```

### 🔄 End-to-End Sequence Diagram

```mermaid
sequenceDiagram
    autonumber
    actor User as End User
    participant UI as Cloud Run Frontend
    participant BQ as BigQuery Database
    participant CF as Cloud Function (Java)
    participant AI as Vertex AI (Gemini-Pro)

    User->>UI: Select book genre & ask for summary
    UI->>BQ: Run SQL query including the Remote Function call
    Note over BQ,CF: BigQuery sends batched prompts as JSON: {"calls": [["prompt"]]}
    BQ->>CF: HTTP POST Request
    CF->>AI: Invoke VertexAI SDK (Gemini-Pro Model)
    AI-->>CF: Generate intelligent summary text
    CF-->>BQ: Return formatted JSON: {"replies": ["summary"]}
    BQ-->>UI: Return SQL Query results containing the AI summaries
    UI-->>User: Render recommendation list and smart summaries
```

---

## 🎯 Project Overview

Our use case centers around these **4 key components**:

1. **Book Database**: The vast BigQuery public dataset of Internet Archive books serves as our comprehensive book catalog.
2. **AI Summarization Engine** *(this repository)*: Google Cloud Functions, built using Java and equipped with the Gemini-Pro language model (via the Vertex AI SDK), generates insightful, on-demand summaries tailored to user requests.
3. **BigQuery Integration**: A remote function within BigQuery calls our Java Cloud Function to deliver on-demand book summaries and themes directly inside SQL query results.
4. **User Interface**: A web application hosted on Cloud Run offers an interactive interface for users to view the results seamlessly.

---

## 📁 Repository Directory Contents

* `src/main/java/cloudcode/bookshelf/Bookshelf.java` - The Java source code of the Cloud Function, handling BigQuery's JSON payload, calling the Gemini-Pro model, and returning the structured response.
* `pom.xml` - Maven project descriptor, containing dependencies for the Cloud Functions Framework and the Vertex AI SDK.
* `.gitignore` - Standard configuration ignoring compiler build artifacts (`target/`) and environment-specific settings (`.vscode/`).

---

## 🚀 Getting Started

### Prerequisites

* A Google Cloud Project with Billing enabled.
* Google Cloud SDK or Cloud Shell.
* Enabled APIs:
  ```bash
  gcloud services enable cloudfunctions.googleapis.com \
                         cloudbuild.googleapis.com \
                         artifactregistry.googleapis.com \
                         run.googleapis.com \
                         logging.googleapis.com \
                         aiplatform.googleapis.com
  ```

### ☕ Local Development & Testing

This project is built using Maven. To run and package it locally:

1. **Build the Application**:
   ```bash
   mvn clean package
   ```

2. **Run the Cloud Functions Framework locally**:
   ```bash
   mvn function:run
   ```

3. **Test the Endpoint**:
   ```bash
   curl -X POST http://localhost:8080/ \
     -H "Content-Type: application/json" \
     -d '{"calls": [["Summarize the book Treasure Island by Robert Louis Stevenson in 2 sentences."]]}'
   ```

### 📦 Deploying to Cloud Functions

To deploy this Java Cloud Function directly to GCP:

```bash
gcloud functions deploy bookshelf-summarizer \
    --gen2 \
    --runtime=java17 \
    --region=us-central1 \
    --entry-point=cloudcode.bookshelf.Bookshelf \
    --trigger-http \
    --allow-unauthenticated
```

---

## 🔗 BigQuery Remote Function Setup

Once the Cloud Function is deployed, you can integrate it into BigQuery:

1. **Create a Cloud Resource Connection**:
   In the BigQuery console, add an external connection of type "Vertex AI, remote functions, and BigQuery Omni" and name it (e.g., `cf-connection`).

2. **Grant Permissions**:
   Ensure the connection's service account has the **Cloud Functions Invoker** role:
   ```bash
   gcloud functions add-iam-policy-binding bookshelf-summarizer \
       --region=us-central1 \
       --member="serviceAccount:YOUR_CONNECTION_SERVICE_ACCOUNT" \
       --role="roles/cloudfunctions.invoker"
   ```

3. **Declare the Remote Function in BigQuery SQL**:
   ```sql
   CREATE OR REPLACE FUNCTION `your_project.your_dataset.summarize_book`(prompt STRING) 
   RETURNS STRING
   REMOTE WITH CONNECTION `your_project.us-central1.cf-connection`
   OPTIONS (
     endpoint = 'https://us-central1-your_project.cloudfunctions.net/bookshelf-summarizer'
   );
   ```

4. **Query the Dataset with AI Summaries**:
   ```sql
   SELECT title, author, summarize_book(CONCAT("Summarize the book ", title, " by ", author, " in 1 sentence.")) as summary
   FROM `bigquery-public-data.internet_archive_books.books`
   LIMIT 5;
   ```
