import React, { useState, useEffect } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { motion } from 'framer-motion';
import { Link2, Plus, BarChart2, ExternalLink, Copy, Check, Trash2, LogOut, Globe, Smartphone, Clock } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';
import axios from 'axios';

// [DEPLOY CHANGE] Original: const API_BASE_URL = 'http://localhost:8080/api/v1';
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1';
// [DEPLOY CHANGE] Original: const ANALYTICS_URL = 'http://localhost:8082/api/v1/analytics';
const ANALYTICS_URL = import.meta.env.VITE_ANALYTICS_URL || 'http://localhost:8082/api/v1/analytics';
// [DEPLOY CHANGE] Original: const REDIRECT_URL = 'http://localhost:8081';
const REDIRECT_URL = import.meta.env.VITE_REDIRECT_URL || 'http://localhost:8081';

export default function DashboardPage() {
    const { user, logout, getAuthHeader, isAuthenticated } = useAuth();
    const navigate = useNavigate();

    const [urls, setUrls] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');
    const [copiedId, setCopiedId] = useState(null);

    // Stats
    const [stats, setStats] = useState({ totalClicks: 0, totalUrls: 0, topCountry: '-' });

    useEffect(() => {
        if (!isAuthenticated) {
            navigate('/login');
            return;
        }
        fetchUrlsAndAnalytics();

        // Refresh instantly when user switches back to this tab
        const handleVisibility = () => {
            if (document.visibilityState === 'visible') {
                fetchUrlsAndAnalytics();
            }
        };
        document.addEventListener('visibilitychange', handleVisibility);
        window.addEventListener('focus', handleVisibility);

        // Also poll every 2 seconds for side-by-side testing
        const interval = setInterval(() => {
            if (document.visibilityState === 'visible') {
                fetchUrlsAndAnalytics();
            }
        }, 2000);

        return () => {
            document.removeEventListener('visibilitychange', handleVisibility);
            window.removeEventListener('focus', handleVisibility);
            clearInterval(interval);
        };
    }, [isAuthenticated]);

    const fetchUrlsAndAnalytics = async () => {
        try {
            // 1. Fetch user's URLs
            const response = await axios.get(`${API_BASE_URL}/urls/my`, {
                headers: getAuthHeader()
            });
            const userUrls = response.data || [];

            // 2. Fetch analytics for each URL
            const today = new Date().toISOString().split('T')[0];
            const yearAgo = new Date(Date.now() - 365 * 24 * 60 * 60 * 1000).toISOString().split('T')[0];

            const enrichedUrls = await Promise.all(
                userUrls.map(async (url) => {
                    try {
                        const [statsRes, countriesRes] = await Promise.all([
                            axios.get(`${ANALYTICS_URL}/${url.shortCode}/stats?startDate=${yearAgo}&endDate=${today}`).catch(() => null),
                            axios.get(`${ANALYTICS_URL}/${url.shortCode}/countries?startDate=${yearAgo}&endDate=${today}`).catch(() => null)
                        ]);
                        return {
                            ...url,
                            clicks: statsRes?.data?.totalClicks || 0,
                            countries: countriesRes?.data || {}
                        };
                    } catch {
                        return { ...url, clicks: 0, countries: {} };
                    }
                })
            );

            setUrls(enrichedUrls);

            // 3. Compute aggregate stats
            const totalClicks = enrichedUrls.reduce((sum, u) => sum + (u.clicks || 0), 0);
            const allCountries = {};
            enrichedUrls.forEach(u => {
                Object.entries(u.countries || {}).forEach(([country, count]) => {
                    allCountries[country] = (allCountries[country] || 0) + count;
                });
            });
            const topCountry = Object.entries(allCountries).sort((a, b) => b[1] - a[1])[0]?.[0] || '-';

            setStats({ totalClicks, totalUrls: enrichedUrls.length, topCountry });
        } catch (err) {
            console.error('Error fetching URLs:', err);
            setError(err.response?.data?.message || err.message || 'Failed to fetch URLs');
            setUrls([]);
        } finally {
            setLoading(false);
        }
    };

    const copyToClipboard = (shortCode) => {
        // [DEPLOY CHANGE] Original: navigator.clipboard.writeText(`http://localhost:8081/${shortCode}`);
        navigator.clipboard.writeText(`${REDIRECT_URL}/${shortCode}`);
        setCopiedId(shortCode);
        setTimeout(() => setCopiedId(null), 2000);
    };

    const handleLogout = () => {
        logout();
        navigate('/');
    };

    return (
        <div className="min-h-screen bg-background text-white">
            {/* Navbar */}
            <nav className="w-full px-6 py-4 border-b border-white/5 bg-surface/50 backdrop-blur-xl sticky top-0 z-50">
                <div className="max-w-7xl mx-auto flex justify-between items-center">
                    <Link to="/" className="flex items-center gap-2">
                        <div className="p-2 bg-gradient-to-tr from-primary to-blue-500 rounded-lg">
                            <Link2 className="w-5 h-5 text-white" />
                        </div>
                        <span className="text-xl font-bold tracking-tight">Shortify.AI</span>
                    </Link>

                    <div className="flex items-center gap-4">
                        <Link
                            to="/"
                            className="px-4 py-2 bg-gradient-to-r from-primary-dark to-blue-600 hover:from-primary hover:to-blue-500 rounded-lg text-sm font-medium flex items-center gap-2 transition-all"
                        >
                            <Plus className="w-4 h-4" />
                            New Link
                        </Link>
                        <button
                            onClick={handleLogout}
                            className="p-2 hover:bg-white/5 rounded-lg transition-colors text-gray-400 hover:text-white"
                            title="Logout"
                        >
                            <LogOut className="w-5 h-5" />
                        </button>
                    </div>
                </div>
            </nav>

            <main className="max-w-7xl mx-auto px-6 py-8">
                {/* Header */}
                <div className="mb-8">
                    <h1 className="text-2xl font-bold">Welcome back{user?.name ? `, ${user.name}` : ''}</h1>
                    <p className="text-gray-400 mt-1">Manage your shortened URLs and view analytics</p>
                </div>

                {/* Stats Cards */}
                <div className="grid grid-cols-1 md:grid-cols-3 gap-6 mb-8">
                    <motion.div
                        initial={{ opacity: 0, y: 20 }}
                        animate={{ opacity: 1, y: 0 }}
                        className="p-6 bg-surface/40 border border-white/10 rounded-2xl backdrop-blur-sm"
                    >
                        <div className="flex items-center gap-3 mb-3">
                            <div className="p-2 bg-blue-500/20 rounded-lg">
                                <BarChart2 className="w-5 h-5 text-blue-400" />
                            </div>
                            <span className="text-gray-400 text-sm font-medium">Total Clicks</span>
                        </div>
                        <p className="text-3xl font-bold">{stats.totalClicks.toLocaleString()}</p>
                    </motion.div>

                    <motion.div
                        initial={{ opacity: 0, y: 20 }}
                        animate={{ opacity: 1, y: 0 }}
                        transition={{ delay: 0.1 }}
                        className="p-6 bg-surface/40 border border-white/10 rounded-2xl backdrop-blur-sm"
                    >
                        <div className="flex items-center gap-3 mb-3">
                            <div className="p-2 bg-purple-500/20 rounded-lg">
                                <Link2 className="w-5 h-5 text-purple-400" />
                            </div>
                            <span className="text-gray-400 text-sm font-medium">Active Links</span>
                        </div>
                        <p className="text-3xl font-bold">{stats.totalUrls}</p>
                    </motion.div>

                    <motion.div
                        initial={{ opacity: 0, y: 20 }}
                        animate={{ opacity: 1, y: 0 }}
                        transition={{ delay: 0.2 }}
                        className="p-6 bg-surface/40 border border-white/10 rounded-2xl backdrop-blur-sm"
                    >
                        <div className="flex items-center gap-3 mb-3">
                            <div className="p-2 bg-emerald-500/20 rounded-lg">
                                <Globe className="w-5 h-5 text-emerald-400" />
                            </div>
                            <span className="text-gray-400 text-sm font-medium">Top Country</span>
                        </div>
                        <p className="text-3xl font-bold">{stats.topCountry}</p>
                    </motion.div>
                </div>

                {/* URLs Table */}
                <div className="bg-surface/40 border border-white/10 rounded-2xl backdrop-blur-sm overflow-hidden">
                    <div className="px-6 py-4 border-b border-white/5">
                        <h2 className="font-semibold">Your Links</h2>
                    </div>

                    {loading ? (
                        <div className="p-12 text-center text-gray-500">
                            <div className="w-8 h-8 border-2 border-primary/30 border-t-primary rounded-full animate-spin mx-auto mb-4" />
                            Loading your links...
                        </div>
                    ) : urls.length === 0 ? (
                        <div className="p-12 text-center">
                            <Link2 className="w-12 h-12 text-gray-600 mx-auto mb-4" />
                            <p className="text-gray-400 mb-4">No links yet</p>
                            <Link
                                to="/"
                                className="inline-flex items-center gap-2 px-4 py-2 bg-primary/20 text-primary rounded-lg hover:bg-primary/30 transition-colors"
                            >
                                <Plus className="w-4 h-4" />
                                Create your first link
                            </Link>
                        </div>
                    ) : (
                        <table className="w-full">
                            <thead>
                                <tr className="text-left text-xs text-gray-500 uppercase tracking-wider border-b border-white/5">
                                    <th className="px-6 py-3">Short URL</th>
                                    <th className="px-6 py-3">Original URL</th>
                                    <th className="px-6 py-3">Clicks</th>
                                    <th className="px-6 py-3">Created</th>
                                    <th className="px-6 py-3"></th>
                                </tr>
                            </thead>
                            <tbody className="divide-y divide-white/5">
                                {urls.map((url, i) => (
                                    <motion.tr
                                        key={url.shortCode}
                                        initial={{ opacity: 0 }}
                                        animate={{ opacity: 1 }}
                                        transition={{ delay: i * 0.05 }}
                                        className="hover:bg-white/5 transition-colors"
                                    >
                                        <td className="px-6 py-4">
                                            <a
                                                // [DEPLOY CHANGE] Original: href={`http://localhost:8081/${url.shortCode}`}
                                                href={`${REDIRECT_URL}/${url.shortCode}`}
                                                target="_blank"
                                                rel="noreferrer"
                                                className="text-primary-dark hover:text-primary font-medium flex items-center gap-1"
                                            >
                                                /{url.shortCode}
                                                <ExternalLink className="w-3 h-3" />
                                            </a>
                                        </td>
                                        <td className="px-6 py-4">
                                            <span className="text-gray-400 truncate block max-w-[300px]" title={url.originalUrl}>
                                                {url.originalUrl}
                                            </span>
                                        </td>
                                        <td className="px-6 py-4">
                                            <span className="font-medium">{url.clicks?.toLocaleString() || 0}</span>
                                        </td>
                                        <td className="px-6 py-4 text-gray-500 text-sm">
                                            {new Date(url.createdAt).toLocaleDateString()}
                                        </td>
                                        <td className="px-6 py-4">
                                            <div className="flex items-center gap-2">
                                                <button
                                                    onClick={() => copyToClipboard(url.shortCode)}
                                                    className="p-2 hover:bg-white/10 rounded-lg transition-colors text-gray-400 hover:text-white"
                                                    title="Copy"
                                                >
                                                    {copiedId === url.shortCode ? (
                                                        <Check className="w-4 h-4 text-emerald-400" />
                                                    ) : (
                                                        <Copy className="w-4 h-4" />
                                                    )}
                                                </button>
                                            </div>
                                        </td>
                                    </motion.tr>
                                ))}
                            </tbody>
                        </table>
                    )}
                </div>
            </main>
        </div>
    );
}
