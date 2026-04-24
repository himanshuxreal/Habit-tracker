import { useState, useEffect, useCallback } from 'react';
import API from '../api/axios';
import Navbar from '../components/Navbar';
import HabitCard from '../components/HabitCard';
import AddHabitModal from '../components/AddHabitModal';
import ProgressBar from '../components/ProgressBar';

/**
 * Main dashboard page – the heart of HabitX
 */
const DashboardPage = ({ user, onLogout, addToast }) => {
  const [habits, setHabits] = useState([]);
  const [dashboard, setDashboard] = useState(null);
  const [isLoading, setIsLoading] = useState(true);
  const [showAddModal, setShowAddModal] = useState(false);
  const [togglingId, setTogglingId] = useState(null);

  // Fetch all data
  const fetchData = useCallback(async () => {
    try {
      const [habitsRes, dashRes] = await Promise.all([
        API.get('/habits'),
        API.get('/dashboard'),
      ]);

      if (habitsRes.data.success) setHabits(habitsRes.data.data);
      if (dashRes.data.success) setDashboard(dashRes.data.data);
    } catch (err) {
      addToast('error', 'Failed to load data. Please refresh.');
    } finally {
      setIsLoading(false);
    }
  }, [addToast]);

  useEffect(() => {
    fetchData();
  }, [fetchData]);

  // Add a new habit
  const handleAddHabit = async (habitName) => {
    try {
      const res = await API.post('/habits', { habitName });
      if (res.data.success) {
        addToast('success', `"${habitName}" added! Let's build a streak 🔥`);
        await fetchData();
      } else {
        addToast('error', res.data.error || 'Failed to add habit');
      }
    } catch (err) {
      addToast('error', err.response?.data?.error || 'Failed to add habit');
      throw err;
    }
  };

  // Toggle habit completion
  const handleToggle = async (habitId) => {
    setTogglingId(habitId);
    try {
      const res = await API.post('/habits/log', { habitId });
      if (res.data.success) {
        const { completed } = res.data.data;
        addToast(
          completed ? 'success' : 'info',
          completed ? 'Great job! Habit completed ✨' : 'Habit unmarked'
        );
        await fetchData();
      }
    } catch (err) {
      addToast('error', 'Failed to update habit');
    } finally {
      setTogglingId(null);
    }
  };

  // Delete a habit
  const handleDelete = async (habitId) => {
    try {
      const res = await API.delete(`/habits/${habitId}`);
      if (res.data.success) {
        addToast('info', 'Habit removed');
        await fetchData();
      }
    } catch (err) {
      addToast('error', 'Failed to delete habit');
    }
  };

  if (isLoading) {
    return (
      <div className="dashboard">
        <Navbar user={user} onLogout={onLogout} />
        <div className="loading-container" style={{ minHeight: '80vh' }}>
          <div className="spinner" />
        </div>
      </div>
    );
  }

  const stats = dashboard || {
    userName: user?.name || 'User',
    date: new Date().toLocaleDateString('en-US', {
      weekday: 'long', year: 'numeric', month: 'long', day: 'numeric',
    }),
    totalHabits: 0,
    completedToday: 0,
    totalCompleted: 0,
    bestStreak: 0,
    completionPercentage: 0,
    weeklyData: [0, 0, 0, 0, 0, 0, 0],
    weeklyLabels: ['MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT', 'SUN'],
  };

  const maxWeekly = Math.max(...(stats.weeklyData || [1]), 1);

  return (
    <div className="dashboard">
      <Navbar user={user} date={stats.date} onLogout={onLogout} />

      <div className="dashboard-content">
        {/* Greeting */}
        <div className="dashboard-greeting">
          <h1>
            Good {getGreeting()}, <span>{stats.userName}</span>
          </h1>
          <p>Here's your habit progress for today. Keep pushing! 💪</p>
        </div>

        {/* Stats Grid */}
        <div className="stats-grid">
          <div className="card stat-card accent" style={{ animationDelay: '0.05s' }}>
            <div className="stat-icon">📊</div>
            <div className="stat-value">{stats.totalHabits}</div>
            <div className="stat-label">Total Habits</div>
          </div>
          <div className="card stat-card success" style={{ animationDelay: '0.1s' }}>
            <div className="stat-icon">✅</div>
            <div className="stat-value">{stats.completedToday}</div>
            <div className="stat-label">Completed Today</div>
          </div>
          <div className="card stat-card warning" style={{ animationDelay: '0.15s' }}>
            <div className="stat-icon">🔥</div>
            <div className="stat-value">{stats.bestStreak}</div>
            <div className="stat-label">Best Streak</div>
          </div>
          <div className="card stat-card info" style={{ animationDelay: '0.2s' }}>
            <div className="stat-icon">🏆</div>
            <div className="stat-value">{stats.totalCompleted}</div>
            <div className="stat-label">All-time Done</div>
          </div>
        </div>

        {/* Main Content Grid */}
        <div className="main-grid">
          {/* Habits Section */}
          <div>
            <div className="section-header">
              <h2 className="section-title">Today's Habits</h2>
              <button
                className="btn btn-primary btn-sm"
                onClick={() => setShowAddModal(true)}
                id="add-habit-btn"
              >
                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round">
                  <line x1="12" y1="5" x2="12" y2="19" />
                  <line x1="5" y1="12" x2="19" y2="12" />
                </svg>
                Add Habit
              </button>
            </div>

            {habits.length === 0 ? (
              <div className="card">
                <div className="empty-state">
                  <div className="empty-state-icon">🎯</div>
                  <h3>No habits yet</h3>
                  <p>Start your journey by adding your first habit. Small steps lead to big changes!</p>
                  <button
                    className="btn btn-primary"
                    onClick={() => setShowAddModal(true)}
                    style={{ marginTop: '16px' }}
                  >
                    <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round">
                      <line x1="12" y1="5" x2="12" y2="19" />
                      <line x1="5" y1="12" x2="19" y2="12" />
                    </svg>
                    Add Your First Habit
                  </button>
                </div>
              </div>
            ) : (
              <div className="habits-grid">
                {habits.map((habit, index) => (
                  <HabitCard
                    key={habit.id}
                    habit={habit}
                    index={index}
                    onToggle={handleToggle}
                    onDelete={handleDelete}
                    isToggling={togglingId === habit.id}
                  />
                ))}
              </div>
            )}
          </div>

          {/* Progress Sidebar */}
          <div className="progress-section">
            {/* Completion Progress */}
            <div className="card progress-card" style={{ animationDelay: '0.1s' }}>
              <h3 className="section-title" style={{ marginBottom: '16px' }}>
                Today's Progress
              </h3>
              <ProgressBar
                value={stats.completionPercentage}
                label="Completion Rate"
              />
              <p style={{
                fontSize: '0.8rem',
                color: 'var(--text-muted)',
                marginTop: '12px',
                textAlign: 'center',
              }}>
                {stats.completedToday} of {stats.totalHabits} habits completed
              </p>
            </div>

            {/* Weekly Overview */}
            <div className="card progress-card" style={{ animationDelay: '0.2s' }}>
              <h3 className="section-title" style={{ marginBottom: '8px' }}>
                Weekly Overview
              </h3>
              <p style={{
                fontSize: '0.75rem',
                color: 'var(--text-muted)',
                marginBottom: '12px',
              }}>
                Habits completed per day
              </p>
              <div className="weekly-chart">
                {stats.weeklyData?.map((count, i) => (
                  <div className="weekly-bar-wrapper" key={i}>
                    <div
                      className="weekly-bar"
                      style={{
                        height: `${Math.max(4, (count / maxWeekly) * 90)}px`,
                        transitionDelay: `${i * 0.05}s`,
                        opacity: count === 0 ? 0.3 : 1,
                      }}
                    >
                      {count > 0 && (
                        <span className="weekly-bar-count">{count}</span>
                      )}
                    </div>
                    <span className="weekly-bar-label">
                      {stats.weeklyLabels?.[i] || ''}
                    </span>
                  </div>
                ))}
              </div>
            </div>

            {/* Motivational Card */}
            <div
              className="card"
              style={{
                background: 'linear-gradient(135deg, rgba(56, 189, 248, 0.08), rgba(139, 92, 246, 0.08))',
                border: '1px solid rgba(56, 189, 248, 0.15)',
                textAlign: 'center',
                padding: '24px',
                animationDelay: '0.3s',
              }}
            >
              <div style={{ fontSize: '2rem', marginBottom: '8px' }}>
                {stats.completionPercentage === 100 ? '🎉' : stats.completionPercentage >= 50 ? '💪' : '🚀'}
              </div>
              <p style={{
                fontSize: '0.875rem',
                fontWeight: 600,
                color: 'var(--text-primary)',
                marginBottom: '4px',
              }}>
                {stats.completionPercentage === 100
                  ? 'Perfect Day!'
                  : stats.completionPercentage >= 50
                  ? 'Great Progress!'
                  : 'Keep Going!'}
              </p>
              <p style={{
                fontSize: '0.8rem',
                color: 'var(--text-muted)',
                lineHeight: 1.5,
              }}>
                {stats.completionPercentage === 100
                  ? "You've completed all your habits today. Amazing work!"
                  : stats.completionPercentage >= 50
                  ? "You're over halfway there. Finish strong!"
                  : "Every small step counts. You've got this!"}
              </p>
            </div>
          </div>
        </div>
      </div>

      {/* Add Habit Modal */}
      <AddHabitModal
        isOpen={showAddModal}
        onClose={() => setShowAddModal(false)}
        onAdd={handleAddHabit}
      />
    </div>
  );
};

/**
 * Returns a time-based greeting
 */
function getGreeting() {
  const hour = new Date().getHours();
  if (hour < 12) return 'morning';
  if (hour < 17) return 'afternoon';
  return 'evening';
}

export default DashboardPage;
