import type { NextFunction, Request, Response } from "express";
import rateLimit from "express-rate-limit";
import { initializeApp, getApps } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";

if (getApps().length === 0) {
  const projectId = process.env.FIREBASE_PROJECT_ID;
  if (projectId) {
    initializeApp({ projectId });
  } else {
    initializeApp();
  }
}

export interface AuthenticatedRequest extends Request {
  firebaseUid?: string;
}

export const apiRateLimiter = rateLimit({
  windowMs: 60 * 1000,
  max: 60,
  standardHeaders: true,
  legacyHeaders: false,
  message: { error: "Too many requests. Please slow down and try again shortly." },
});

export const recognitionRateLimiter = rateLimit({
  windowMs: 60 * 1000,
  max: 15,
  standardHeaders: true,
  legacyHeaders: false,
  message: { error: "Recognition rate limit reached. Please wait a minute before retrying." },
});

/**
 * Logs request metadata safely without ever printing audio, images, or Authorization headers.
 */
export function safeRequestLogger(req: Request, res: Response, next: NextFunction): void {
  const startedAt = Date.now();
  res.on("finish", () => {
    const durationMs = Date.now() - startedAt;
    console.info(
      JSON.stringify({
        method: req.method,
        path: req.path,
        status: res.statusCode,
        durationMs,
      })
    );
  });
  next();
}

/**
 * Verifies Firebase ID token when supplied; allows anonymous/guest access cleanly.
 */
export async function optionalFirebaseAuth(
  req: AuthenticatedRequest,
  res: Response,
  next: NextFunction
): Promise<void> {
  const authHeader = req.headers.authorization;
  if (!authHeader || !authHeader.startsWith("Bearer ")) {
    next();
    return;
  }

  const token = authHeader.slice("Bearer ".length).trim();
  if (!token) {
    next();
    return;
  }

  try {
    const decoded = await getAuth().verifyIdToken(token);
    req.firebaseUid = decoded.uid;
    next();
  } catch {
    res.status(401).json({ error: "Invalid or expired Firebase authentication token." });
  }
}
