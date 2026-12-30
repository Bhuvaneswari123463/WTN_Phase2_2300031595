import { Component, useEffect, useRef, useState } from 'react';

class ClassLifecycle extends Component {
  constructor(props) {
    super(props);
    this.state = { ticks: 0 };
  }

  componentDidMount() {
    console.log('ClassLifecycle: componentDidMount');
  }

  componentDidUpdate(prevProps, prevState) {
    if (prevState.ticks !== this.state.ticks) {
      console.log('ClassLifecycle: componentDidUpdate -> ticks =', this.state.ticks);
    }
  }

  componentWillUnmount() {
    console.log('ClassLifecycle: componentWillUnmount');
  }

  render() {
    return (
      <div style={{ padding: '0.75rem', border: '1px solid #cbd5e1', borderRadius: 8 }}>
        <h3>Class Component Lifecycle</h3>
        <p>Ticks: {this.state.ticks}</p>
        <button onClick={() => this.setState((s) => ({ ticks: s.ticks + 1 }))}>Update Class State</button>
      </div>
    );
  }
}

function EffectLifecycle() {
  const [ticks, setTicks] = useState(0);

  useEffect(() => {
    console.log('EffectLifecycle: mounted (useEffect [])');
    return () => console.log('EffectLifecycle: unmounted (cleanup)');
  }, []);

  useEffect(() => {
    if (ticks > 0) {
      console.log('EffectLifecycle: updated -> ticks =', ticks);
    }
  }, [ticks]);

  return (
    <div style={{ padding: '0.75rem', border: '1px solid #cbd5e1', borderRadius: 8 }}>
      <h3>Functional useEffect Lifecycle</h3>
      <p>Ticks: {ticks}</p>
      <button onClick={() => setTicks((t) => t + 1)}>Update Hook State</button>
    </div>
  );
}

export default function App() {
  const [name, setName] = useState('');
  const [submitted, setSubmitted] = useState('');
  const [showLifecycle, setShowLifecycle] = useState(true);
  const inputRef = useRef(null);
  const boxRef = useRef(null);

  const handleSubmit = (e) => {
    e.preventDefault();
    setSubmitted(inputRef.current ? inputRef.current.value : name);
  };

  const focusAndHighlight = () => {
    inputRef.current?.focus();
    if (boxRef.current) {
      boxRef.current.style.background = '#e0f2fe';
    }
  };

  return (
    <main style={{ maxWidth: 800, margin: '2rem auto', fontFamily: 'system-ui, sans-serif', display: 'grid', gap: '1.5rem' }}>
      <h1>Exercise 17: Events, Refs &amp; Lifecycle</h1>

      <section ref={boxRef} style={{ padding: '1rem', borderRadius: 8, border: '1px solid #cbd5e1' }}>
        <h2>1 &amp; 2. Events (onClick, onChange, onSubmit) + useRef</h2>
        <form onSubmit={handleSubmit}>
          <input
            ref={inputRef}
            value={name}
            onChange={(e) => setName(e.target.value)}
            placeholder="Enter student name"
          />{' '}
          <button type="submit">Submit</button>{' '}
          <button type="button" onClick={focusAndHighlight}>Focus &amp; Highlight DOM</button>
        </form>
        {submitted && <p>Submitted via onSubmit/useRef: <strong>{submitted}</strong></p>}
      </section>

      <section>
        <h2>3 &amp; 4. Class Lifecycle vs useEffect</h2>
        <button onClick={() => setShowLifecycle((v) => !v)}>
          {showLifecycle ? 'Unmount Lifecycle Components' : 'Mount Lifecycle Components'}
        </button>
        {showLifecycle && (
          <div style={{ display: 'grid', gap: '1rem', marginTop: '1rem' }}>
            <ClassLifecycle />
            <EffectLifecycle />
          </div>
        )}
      </section>
    </main>
  );
}
