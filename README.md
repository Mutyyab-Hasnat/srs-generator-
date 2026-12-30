# AI-Based SRS Generator (Java Swing)

Describe a project in plain words; the app derives vision, scope, actors, FRs, NFRs, use cases and a class
model with a free AI API, shows the key results on a dashboard, and exports the full SRS as a PDF.

## Setup
1. Install JDK 17+ and Maven (NetBeans includes Maven).
2. Copy `config.properties.example` to `config.properties` (project root) and add a free key:
   Groq (https://console.groq.com/keys) and/or Google AI Studio (https://aistudio.google.com/apikey).
3. Run: `mvn compile exec:java` (or `mvn package` then `java -jar target/srs-generator-1.0.jar`).

## Structure
- `llm/` Strategy (`LlmProvider`), Factory (`Providers`), failover (`ProviderChain`)
- `service/` pipeline (`SrsGenerator`, `Prompts`), diagrams (`DiagramService`, PlantUML)
- `export/` `PdfExporter` (OpenPDF)
- `ui/` Swing + FlatLaf dark theme
