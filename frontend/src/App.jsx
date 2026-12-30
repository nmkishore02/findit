import { BrowserRouter, Route, Routes } from "react-router-dom";
import "./App.css";
import Footer from "./components/Footer";
import Navbar from "./components/Navbar";
import ProtectedRoute from "./components/ProtectedRoute";
import ScrollToTop from "./components/ScrollToTop";
import { AuthProvider } from "./context/AuthContext";
import { FlashProvider } from "./context/FlashContext";
import DashboardPage from "./pages/DashboardPage";
import EditItemPage from "./pages/EditItemPage";
import HomePage from "./pages/HomePage";
import ItemDetailPage from "./pages/ItemDetailPage";
import LoginPage from "./pages/LoginPage";
import NotFoundPage from "./pages/NotFoundPage";
import RegisterPage from "./pages/RegisterPage";
import ReportItemPage from "./pages/ReportItemPage";

// Page map:
//   /                 Home: hero, statistics, search + filters, item list   (public)
//   /login            Login                                                  (public)
//   /register         Registration                                           (public)
//   /items/:id        Item details                                           (public)
//   /report           Create a lost / found report                           (login required)
//   /items/:id/edit   Edit a report                                          (login required, owner only)
//   /dashboard        Profile + my reports                                   (login required)
function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <FlashProvider>
          <ScrollToTop />
          <div className="app">
            <Navbar />

            <main>
              <Routes>
                <Route path="/" element={<HomePage />} />
                <Route path="/login" element={<LoginPage />} />
                <Route path="/register" element={<RegisterPage />} />
                <Route path="/items/:id" element={<ItemDetailPage />} />
                <Route
                  path="/report"
                  element={
                    <ProtectedRoute>
                      <ReportItemPage />
                    </ProtectedRoute>
                  }
                />
                <Route
                  path="/items/:id/edit"
                  element={
                    <ProtectedRoute>
                      <EditItemPage />
                    </ProtectedRoute>
                  }
                />
                <Route
                  path="/dashboard"
                  element={
                    <ProtectedRoute>
                      <DashboardPage />
                    </ProtectedRoute>
                  }
                />
                <Route path="*" element={<NotFoundPage />} />
              </Routes>
            </main>

            <Footer />
          </div>
        </FlashProvider>
      </AuthProvider>
    </BrowserRouter>
  );
}

export default App;
