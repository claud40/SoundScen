import "dotenv/config";
import cors from "cors";
import express from "express";
import helmet from "helmet";
import {
  apiRateLimiter,
  optionalFirebaseAuth,
  safeRequestLogger,
} from "./middleware/security.js";
import { apiRouter } from "./routes/apiRoutes.js";

const app = express();
app.set("trust proxy", 1);
const port = Number(process.env.PORT || 8080);

class CorsOriginError extends Error {
  constructor() {
    super("Origin not allowed by CORS");
    this.name = "CorsOriginError";
  }
}

const allowedOrigins = (process.env.ALLOWED_ORIGINS || "")
  .split(",")
  .map((o) => o.trim())
  .filter(Boolean);

app.use(helmet());
app.use(
  cors({
    origin: (origin, callback) => {
      if (!origin || allowedOrigins.includes(origin)) {
        callback(null, true);
      } else {
        callback(new CorsOriginError());
      }
    },
  })
);
app.use(express.json({ limit: "12mb" }));
app.use(safeRequestLogger);
app.use("/api/v1", apiRateLimiter, optionalFirebaseAuth, apiRouter);

app.use((err: unknown, _req: express.Request, res: express.Response, _next: express.NextFunction) => {
  if (err instanceof CorsOriginError) {
    res.status(403).json({ error: "Origin not allowed." });
    return;
  }
  if (err instanceof SyntaxError) {
    res.status(400).json({ error: "Malformed JSON request body." });
    return;
  }
  console.error("Unhandled server error:", err instanceof Error ? err.message : "unknown");
  res.status(500).json({ error: "Internal server error." });
});

app.listen(port, "0.0.0.0", () => {
  console.info(`SoundScene backend listening on port ${port}`);
});
