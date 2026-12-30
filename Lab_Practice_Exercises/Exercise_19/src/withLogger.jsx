import { useEffect } from 'react';

/**
 * Higher Order Component that logs component mounts and props.
 */
export function withLogger(WrappedComponent, label) {
  return function LoggedComponent(props) {
    useEffect(() => {
      console.log(`[withLogger] Mounted ${label}`, props);
    }, [props]);

    return (
      <div style={{ borderLeft: '4px solid #2563eb', paddingLeft: '0.75rem', marginBottom: '0.75rem' }}>
        <small style={{ color: '#2563eb' }}>Logged by withLogger({label})</small>
        <WrappedComponent {...props} />
      </div>
    );
  };
}
