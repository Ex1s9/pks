import { Component } from 'react'

export class ErrorBoundary extends Component {
  state = { error: null }

  static getDerivedStateFromError(error) {
    return { error }
  }

  render() {
    if (!this.state.error) return this.props.children
    return (
      <section className="error-state" role="alert">
        <h1>Не удалось открыть страницу</h1>
        <p>Попробуйте перейти к заявкам или обновить страницу.</p>
        <div className="actions">
          <button onClick={() => {
            this.setState({ error: null })
            this.props.onReset()
          }}>К заявкам</button>
          <button onClick={() => window.location.reload()}>Обновить</button>
        </div>
      </section>
    )
  }
}
