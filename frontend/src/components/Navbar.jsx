import Logo from './Logo';

/**
 * Top navigation bar component
 */
const Navbar = ({ user, date, onLogout }) => {
  const getInitials = (name) => {
    return name
      .split(' ')
      .map((n) => n[0])
      .join('')
      .toUpperCase()
      .slice(0, 2);
  };

  return (
    <nav className="navbar">
      <div className="navbar-brand">
        <Logo size={28} />
        HabitX
      </div>

      <div className="navbar-right">
        {date && <span className="navbar-date">{date}</span>}
        {user && (
          <>
            <div className="navbar-user">
              <div className="navbar-user-avatar">
                {getInitials(user.name)}
              </div>
              <span>{user.name}</span>
            </div>
            <button
              className="btn btn-logout"
              onClick={onLogout}
              id="logout-btn"
            >
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                <path d="M9 21H5a2 2 0 01-2-2V5a2 2 0 012-2h4" />
                <polyline points="16 17 21 12 16 7" />
                <line x1="21" y1="12" x2="9" y2="12" />
              </svg>
              Logout
            </button>
          </>
        )}
      </div>
    </nav>
  );
};

export default Navbar;
