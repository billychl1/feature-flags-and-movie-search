# Movie Search UI

A Vue.js 3 frontend application built with TypeScript for searching movies using the OMDb API, with feature flag support.

## Features

- **Movie Search**: Search for movies by title using the OMDb API
- **Real-time Feature Flags**: 
  - `dark_mode`: Toggle between light and dark themes
  - `maintenance_mode`: Display maintenance banner and disable search functionality
- **Responsive Design**: Works on desktop and mobile devices
- **Real-time Updates**: Connects to feature flag service via Server-Sent Events (SSE)
- **Type Safety**: Full TypeScript support with proper type definitions

## Architecture

- **Frontend**: Vue.js 3 with Composition API and TypeScript
- **Build Tool**: Vite with TypeScript support
- **Styling**: Custom CSS with theme support
- **API Integration**: 
  - Movie Search Service (port 8082)
  - Feature Flags Service (port 8081)
- **Real-time Communication**: Server-Sent Events for flag updates

## Development

### Prerequisites
- Node.js 18+
- Docker and Docker Compose

### Local Development

1. Install dependencies:
   ```bash
   npm install
   ```

2. Type check the code:
   ```bash
   npm run type-check
   ```

3. Start development server:
   ```bash
   npm run dev
   ```

4. Build for production:
   ```bash
   npm run build
   ```

### Docker Deployment

The application is containerized and deployed via docker-compose:

```bash
docker-compose up movie-search-ui
```

## TypeScript Features

The application includes:
- **Strict Type Checking**: Full TypeScript configuration with strict mode
- **Interface Definitions**: Proper types for Movie, FeatureFlags, and API responses
- **Composition API**: Modern Vue 3 setup with TypeScript support
- **Type-safe Event Handling**: Properly typed event handlers and API calls

## Feature Flags Integration

The application automatically connects to the feature flags service and:

1. **Fetches initial flags** on startup from `http://localhost:8081/flags`
2. **Subscribes to real-time updates** via SSE at `http://localhost:8081/flags/stream`
3. **Respects flag states**:
   - `dark_mode`: Switches UI theme
   - `maintenance_mode`: Shows maintenance banner and disables search

## API Endpoints Used

- **Movie Search**: `GET http://localhost:8082/search?title={query}`
- **Feature Flags**: `GET http://localhost:8081/flags`
- **Flag Updates**: `SSE http://localhost:8081/flags/stream`

## Ports

- **Development**: 3000
- **Production (Docker)**: 3002

## Environment

The application runs in Docker and communicates with:
- Movie Search Service (localhost:8082)
- Feature Flags Service (localhost:8081)

## TypeScript Configuration

- `tsconfig.json` - Main TypeScript configuration
- `tsconfig.app.json` - Application-specific TypeScript settings
- `tsconfig.node.json` - Node.js tooling TypeScript configuration
- `env.d.ts` - Environment type declarations
