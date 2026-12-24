import { StrictMode } from "react"
import { createRoot } from "react-dom/client"
import { BrowserRouter } from "react-router-dom"
import { HelmetProvider } from "react-helmet-async"
import { Toaster } from "react-hot-toast"
import App from "./App.jsx"
import { AuthProvider } from "./lib/AuthContext.jsx"
import { LanguageProvider } from "./i18n/LanguageContext.jsx"
import "./styles/index.css"

createRoot(document.getElementById("root")).render(
  <StrictMode>
    <HelmetProvider>
      <BrowserRouter>
        <LanguageProvider>
          <AuthProvider>
            <App />
            <Toaster
              position="bottom-center"
              toastOptions={{
                duration: 5000,
                style: {
                  maxWidth: "26rem",
                  padding: "0.8rem 1.1rem",
                  borderRadius: "999px",
                  background: "var(--navy)",
                  color: "#fff",
                  fontSize: "0.9375rem",
                },
                success: { iconTheme: { primary: "var(--blue)", secondary: "var(--navy)" } },
                error: { iconTheme: { primary: "#ffb4a9", secondary: "var(--navy)" } },
              }}
            />
          </AuthProvider>
        </LanguageProvider>
      </BrowserRouter>
    </HelmetProvider>
  </StrictMode>
)
