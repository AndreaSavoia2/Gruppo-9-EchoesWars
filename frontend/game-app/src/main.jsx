import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './styles/main.scss'
import App from './App.jsx'
import { applyLanguage } from './utils/language'

// 🌍 The language chosen by the user goes into the lang attribute of the page
applyLanguage()

// Starts React inside <div id="root"> of index.html
createRoot(document.getElementById('root')).render(
  <StrictMode>
    <App />
  </StrictMode>,
)
