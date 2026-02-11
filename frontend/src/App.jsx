import React, { useState } from 'react';
import { BrowserRouter, Routes, Route, Link, useNavigate } from 'react-router-dom';
import { motion } from 'framer-motion';
import { Link2, ArrowRight, BarChart2, Zap, Puzzle, Copy, Check, MessageCircle } from 'lucide-react';
import axios from 'axios';

import { AuthProvider, useAuth } from './hooks/useAuth';
import LoginPage from './pages/LoginPage';
import SignupPage from './pages/SignupPage';
import DashboardPage from './pages/DashboardPage';

// [DEPLOY CHANGE] Original: const API_BASE_URL = 'http://localhost:8080/api/v1/urls';
const API_BASE_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080/api/v1/urls';

function HomePage() {
    const [originalUrl, setOriginalUrl] = useState('');
    const [loading, setLoading] = useState(false);
    const [result, setResult] = useState(null);
    const [error, setError] = useState('');
    const [copied, setCopied] = useState(false);

    const { isAuthenticated, getAuthHeader } = useAuth();

    const handleSubmit = async (e) => {
        e.preventDefault();
        if (!originalUrl.trim()) {
            setError('Please enter a URL');
            return;
        }

        setLoading(true);
        setError('');
        setResult(null);

        try {
            console.log('=== URL SHORTENER v3 - SIMPLE ===');
            const response = await axios.post(API_BASE_URL, {
                originalUrl: originalUrl.trim()
            }, {
                headers: getAuthHeader()
            });
            console.log('Success:', response.data);
            setResult(response.data);
        } catch (err) {
            console.error('Error v3:', err);
            console.error('Response:', err.response);
            console.error('Response data:', err.response?.data);
            setError(`Error: ${err.response?.status || 'Network'} - ${err.response?.data?.message || err.message}`);
        } finally {
            setLoading(false);
        }
    };

    const copyToClipboard = () => {
        if (result?.shortUrl) {
            navigator.clipboard.writeText(result.shortUrl);
            setCopied(true);
            setTimeout(() => setCopied(false), 2000);
        }
    };

    return (
        <div className="min-h-screen bg-[#0a0f1a] text-white">
            {/* Subtle grid background */}
            <div className="fixed inset-0 bg-[url('data:image/svg+xml,%3Csvg%20width%3D%2260%22%20height%3D%2260%22%20viewBox%3D%220%200%2060%2060%22%20xmlns%3D%22http%3A%2F%2Fwww.w3.org%2F2000%2Fsvg%22%3E%3Cpath%20d%3D%22M0%200h60v60H0z%22%20fill%3D%22none%22%2F%3E%3Cpath%20d%3D%22M0%200h1v60H0zM59%200h1v60h-1zM0%200v1h60V0zM0%2059v1h60v-1z%22%20fill%3D%22%23ffffff05%22%2F%3E%3C%2Fsvg%3E')] opacity-40 pointer-events-none" />

            {/* Navbar */}
            <nav className="relative z-10 max-w-6xl mx-auto px-6 py-5">
                <div className="flex items-center justify-between">
                    {/* Logo */}
                    <Link to="/" className="flex items-center gap-2">
                        <div className="w-8 h-8 bg-[#25D366] rounded-lg flex items-center justify-center">
                            <Link2 className="w-4 h-4 text-white" />
                        </div>
                        <span className="text-lg font-semibold">URLify</span>
                    </Link>

                    {/* Center Nav */}
                    <div className="hidden md:flex items-center gap-8 text-sm text-gray-400">
                        <a href="#features" className="hover:text-white transition-colors">Features</a>
                        <a href="#pricing" className="hover:text-white transition-colors">Pricing</a>
                        <a href="#" className="hover:text-white transition-colors">Resources</a>
                    </div>

                    {/* Right buttons */}
                    <div className="flex items-center gap-3">
                        {isAuthenticated ? (
                            <Link to="/dashboard" className="px-4 py-2 bg-[#25D366] hover:bg-[#20bd5a] rounded-lg text-sm font-medium transition-colors">
                                Dashboard
                            </Link>
                        ) : (
                            <>
                                <Link to="/login" className="px-4 py-2 text-sm text-gray-300 hover:text-white border border-gray-700 rounded-lg transition-colors">
                                    Login
                                </Link>
                                <Link to="/signup" className="px-4 py-2 bg-[#25D366] hover:bg-[#20bd5a] rounded-lg text-sm font-medium transition-colors">
                                    Get Started
                                </Link>
                            </>
                        )}
                    </div>
                </div>
            </nav>

            {/* Hero */}
            <main className="relative z-10">
                <section className="max-w-4xl mx-auto px-6 pt-16 pb-20 text-center">
                    <motion.div
                        initial={{ opacity: 0, y: 20 }}
                        animate={{ opacity: 1, y: 0 }}
                        transition={{ duration: 0.5 }}
                    >
                        <h1 className="text-4xl md:text-5xl lg:text-6xl font-bold mb-6 leading-tight">
                            Fast Links for{' '}
                            <span className="text-[#25D366]">WhatsApp & SMS</span>
                        </h1>
                        <p className="text-gray-400 text-lg max-w-2xl mx-auto mb-10 leading-relaxed">
                            Boost your marketing campaigns with a secure, high-speed URL shortener optimized for messaging apps. Track clicks, analyze performance, and integrate seamlessly.
                        </p>
                    </motion.div>

                    {/* URL Input */}
                    <motion.form
                        initial={{ opacity: 0, y: 20 }}
                        animate={{ opacity: 1, y: 0 }}
                        transition={{ duration: 0.5, delay: 0.1 }}
                        onSubmit={handleSubmit}
                        className="max-w-xl mx-auto"
                    >
                        <div className="flex bg-[#111827] border border-gray-800 rounded-xl p-1.5 focus-within:border-[#25D366]/50 transition-colors">
                            <input
                                type="url"
                                required
                                value={originalUrl}
                                onChange={(e) => setOriginalUrl(e.target.value)}
                                placeholder="Paste your long URL here..."
                                className="flex-1 bg-transparent px-4 py-3 text-sm outline-none placeholder:text-gray-500"
                            />
                            <button
                                type="submit"
                                disabled={loading}
                                className="px-5 py-3 bg-[#25D366] hover:bg-[#20bd5a] rounded-lg text-sm font-medium transition-colors flex items-center gap-2 disabled:opacity-60"
                            >
                                {loading ? (
                                    <div className="w-4 h-4 border-2 border-white/30 border-t-white rounded-full animate-spin" />
                                ) : (
                                    <Link2 className="w-4 h-4" />
                                )}
                                Shorten & Track
                            </button>
                        </div>
                    </motion.form>

                    {/* Result */}
                    {result && (
                        <motion.div
                            initial={{ opacity: 0, y: 10 }}
                            animate={{ opacity: 1, y: 0 }}
                            className="mt-6 max-w-xl mx-auto"
                        >
                            <div className="flex items-center justify-between bg-[#111827] border border-[#25D366]/30 rounded-xl px-5 py-4">
                                <a href={result.shortUrl} target="_blank" rel="noreferrer" className="text-[#25D366] font-medium text-lg hover:underline">
                                    {result.shortUrl}
                                </a>
                                <button
                                    onClick={copyToClipboard}
                                    className="px-4 py-2 bg-[#1f2937] hover:bg-[#374151] rounded-lg text-sm flex items-center gap-2 transition-colors"
                                >
                                    {copied ? <Check className="w-4 h-4 text-[#25D366]" /> : <Copy className="w-4 h-4" />}
                                    {copied ? 'Copied!' : 'Copy'}
                                </button>
                            </div>
                        </motion.div>
                    )}

                    {error && (
                        <p className="mt-4 text-red-400 text-sm">{error}</p>
                    )}
                </section>

                {/* Features */}
                <section id="features" className="max-w-5xl mx-auto px-6 py-16">
                    <div className="grid md:grid-cols-3 gap-6">
                        <FeatureCard
                            icon={<BarChart2 className="w-6 h-6 text-[#25D366]" />}
                            title="Real-Time Analytics"
                            description="Monitor clicks, location data, and device type instantly. Optimize your campaigns with actionable insights."
                        />
                        <FeatureCard
                            icon={<Zap className="w-6 h-6 text-[#25D366]" />}
                            title="Lightning-Fast Redirection"
                            description="Instant loading times ensure a smooth user experience, reducing bounce rates in chats."
                        />
                        <FeatureCard
                            icon={<Puzzle className="w-6 h-6 text-[#25D366]" />}
                            title="Seamless Integrations"
                            description="Connect with your favorite marketing tools and CRMs for automated workflows."
                        />
                    </div>
                </section>

                {/* Pricing */}
                <section id="pricing" className="max-w-5xl mx-auto px-6 py-16">
                    <h2 className="text-3xl font-bold text-center mb-4">Simple, Transparent Pricing</h2>
                    <p className="text-gray-400 text-center mb-12">Start free, scale when you need</p>

                    <div className="grid md:grid-cols-3 gap-6">
                        {/* Free */}
                        <div className="bg-[#111827] border border-gray-800 rounded-2xl p-6">
                            <h3 className="text-lg font-semibold mb-1">Free Forever</h3>
                            <div className="mb-4">
                                <span className="text-3xl font-bold">$0</span>
                                <span className="text-gray-500 text-sm">/month</span>
                            </div>
                            <ul className="space-y-3 text-sm text-gray-400 mb-6">
                                <li className="flex items-center gap-2"><Check className="w-4 h-4 text-[#25D366]" /> Limited clicks</li>
                                <li className="flex items-center gap-2"><Check className="w-4 h-4 text-[#25D366]" /> Basic analytics</li>
                                <li className="flex items-center gap-2"><Check className="w-4 h-4 text-[#25D366]" /> Community support</li>
                            </ul>
                            <Link to="/signup" className="block w-full py-2.5 text-center border border-gray-700 hover:border-gray-600 rounded-lg text-sm transition-colors">
                                Get Started
                            </Link>
                        </div>

                        {/* Pro */}
                        <div className="bg-[#111827] border-2 border-[#25D366] rounded-2xl p-6 relative">
                            <div className="absolute -top-3 left-1/2 -translate-x-1/2 px-3 py-1 bg-[#25D366] text-xs font-semibold rounded-full">
                                Most Popular
                            </div>
                            <h3 className="text-lg font-semibold mb-1">Pro Plan</h3>
                            <div className="mb-4">
                                <span className="text-3xl font-bold">$29</span>
                                <span className="text-gray-500 text-sm">/month</span>
                            </div>
                            <ul className="space-y-3 text-sm text-gray-400 mb-6">
                                <li className="flex items-center gap-2"><Check className="w-4 h-4 text-[#25D366]" /> Unlimited clicks</li>
                                <li className="flex items-center gap-2"><Check className="w-4 h-4 text-[#25D366]" /> Advanced analytics</li>
                                <li className="flex items-center gap-2"><Check className="w-4 h-4 text-[#25D366]" /> Custom domains</li>
                                <li className="flex items-center gap-2"><Check className="w-4 h-4 text-[#25D366]" /> Priority email support</li>
                            </ul>
                            <Link to="/signup" className="block w-full py-2.5 text-center bg-[#25D366] hover:bg-[#20bd5a] rounded-lg text-sm font-medium transition-colors">
                                Get Started
                            </Link>
                        </div>

                        {/* Enterprise */}
                        <div className="bg-[#111827] border border-gray-800 rounded-2xl p-6">
                            <h3 className="text-lg font-semibold mb-1">Enterprise</h3>
                            <div className="mb-4">
                                <span className="text-3xl font-bold">Custom</span>
                            </div>
                            <ul className="space-y-3 text-sm text-gray-400 mb-6">
                                <li className="flex items-center gap-2"><Check className="w-4 h-4 text-[#25D366]" /> Dedicated support</li>
                                <li className="flex items-center gap-2"><Check className="w-4 h-4 text-[#25D366]" /> API access</li>
                                <li className="flex items-center gap-2"><Check className="w-4 h-4 text-[#25D366]" /> Bulk link creation</li>
                                <li className="flex items-center gap-2"><Check className="w-4 h-4 text-[#25D366]" /> SLA guarantees</li>
                            </ul>
                            <a href="mailto:sales@urlify.io" className="block w-full py-2.5 text-center border border-gray-700 hover:border-gray-600 rounded-lg text-sm transition-colors">
                                Contact Sales
                            </a>
                        </div>
                    </div>
                </section>

                {/* Footer */}
                <footer className="border-t border-gray-800 mt-16">
                    <div className="max-w-6xl mx-auto px-6 py-8 flex flex-col md:flex-row items-center justify-between gap-4">
                        <div className="flex items-center gap-2">
                            <div className="w-6 h-6 bg-[#25D366] rounded flex items-center justify-center">
                                <Link2 className="w-3 h-3 text-white" />
                            </div>
                            <span className="text-sm text-gray-400">© 2026 URLify. All rights reserved.</span>
                        </div>
                        <div className="flex items-center gap-6 text-sm text-gray-500">
                            <a href="#" className="hover:text-white transition-colors">Privacy</a>
                            <a href="#" className="hover:text-white transition-colors">Terms</a>
                            <a href="#" className="hover:text-white transition-colors">Support</a>
                        </div>
                    </div>
                </footer>
            </main>
        </div>
    );
}

function FeatureCard({ icon, title, description }) {
    return (
        <div className="bg-[#111827] border border-gray-800 rounded-xl p-6 hover:border-gray-700 transition-colors">
            <div className="w-12 h-12 bg-[#25D366]/10 rounded-lg flex items-center justify-center mb-4">
                {icon}
            </div>
            <h3 className="font-semibold mb-2">{title}</h3>
            <p className="text-sm text-gray-400 leading-relaxed">{description}</p>
        </div>
    );
}

function App() {
    return (
        <BrowserRouter>
            <AuthProvider>
                <Routes>
                    <Route path="/" element={<HomePage />} />
                    <Route path="/login" element={<LoginPage />} />
                    <Route path="/signup" element={<SignupPage />} />
                    <Route path="/dashboard" element={<DashboardPage />} />
                </Routes>
            </AuthProvider>
        </BrowserRouter>
    );
}

export default App;
