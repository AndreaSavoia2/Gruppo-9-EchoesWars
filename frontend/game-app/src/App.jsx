import { BrowserRouter, Navigate, Route, Routes } from 'react-router'
import { UserProvider } from './context/UserContext'
import Dashboard from './pages/Dashboard'
import HowToPlay from './pages/HowToPlay'
import ChooseRandomDeck from './pages/ChooseRandomDeck'
import SearchOpponent from './pages/SearchOpponent'
import Match from './pages/Match'
import MatchDetails from './pages/MatchDetails'
import Replay from './pages/Replay'
import ChooseFriend from './pages/ChooseFriend'
import ChooseChallengeDeck from './pages/ChooseChallengeDeck'
import ChallengeWaiting from './pages/ChallengeWaiting'
import Collection from './pages/Collection'
import CardDetail from './pages/CardDetail'
import Packs from './pages/Packs'
import Decks from './pages/Decks'
import NewDeck from './pages/NewDeck'
import DeckEditor from './pages/DeckEditor'
import Trades from './pages/Trades'
import NewProposal from './pages/NewProposal'
import ConfirmTrade from './pages/ConfirmTrade'
import Friends from './pages/Friends'
import Requests from './pages/Requests'
import AcceptChallenge from './pages/AcceptChallenge'
import Shop from './pages/Shop'
import Profile from './pages/Profile'
import EditAvatar from './pages/EditAvatar'
import ChangePassword from './pages/ChangePassword'
import AccountData from './pages/AccountData'
import Language from './pages/Language'
import EchoTrials from './pages/EchoTrials'
import MatchHistory from './pages/MatchHistory'
import DailyLogins from './pages/DailyLogins'
import FirstLogin from './pages/FirstLogin'
import AppGuard from './components/AppGuard'
import ComingSoonPage from './pages/ComingSoonPage'
import Login from './pages/Login'
import Register from './pages/Register'
import ForgotPassword from './pages/ForgotPassword'
import ResetPassword from './pages/ResetPassword'
import { readToken } from './api/token'
import { LanguageProvider } from './i18n/LanguageContext'

/**
 * The whole app: the router decides which page to show for every address.
 *   /login and /register → open to everybody
 *   every other address  → only for logged users (see LoggedApp)
 *
 * @returns {JSX.Element}
 */
export default function App() {
  return (
    // BrowserRouter: reads the address in the browser bar
    // LanguageProvider: gives the t() function (translations) to every page
    <LanguageProvider>
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />
        <Route path="/forgot-password" element={<ForgotPassword />} />
        <Route path="/reset-password" element={<ResetPassword />} />
        {/* "/*" = any other address: it goes to the logged part of the app */}
        <Route path="/*" element={<LoggedApp />} />
      </Routes>
    </BrowserRouter>
    </LanguageProvider>
  )
}

/**
 * The part of the app for logged users.
 * No token → straight to the Login page.
 * With a token: UserProvider downloads the user data ONCE, AppGuard checks network,
 * server and first login, then Routes shows the right page.
 *
 * @returns {JSX.Element}
 */
function LoggedApp() {
  if (!readToken()) return <Navigate to="/login" replace />

  return (
    <UserProvider>
      <AppGuard>
        {/* Routes: "if the address is X, show page Y". ":id" = variable part: /match/42, /match/43... */}
        <Routes>
          <Route path="/" element={<Dashboard />} />
          <Route path="/play" element={<HowToPlay />} />
          <Route path="/play/random" element={<ChooseRandomDeck />} />
          <Route path="/play/search/:id" element={<SearchOpponent />} />
          <Route path="/play/friend" element={<ChooseFriend />} />
          <Route path="/play/friend/:userId" element={<ChooseChallengeDeck />} />
          <Route path="/challenge/:id" element={<ChallengeWaiting />} />
          {/* ":id" = variable part: /match/42, /match/43... */}
          <Route path="/match/:id" element={<Match />} />
          <Route path="/match/:id/details" element={<MatchDetails />} />
          <Route path="/match/:id/battle" element={<Replay way="battle" />} />
          <Route path="/match/:id/replay" element={<Replay way="replay" />} />
          <Route path="/collection" element={<Collection />} />
          <Route path="/collection/card/:id" element={<CardDetail />} />
          <Route path="/collection/packs" element={<Packs />} />
          <Route path="/collection/decks" element={<Decks />} />
          <Route path="/collection/decks/new" element={<NewDeck />} />
          <Route path="/collection/decks/new/cards" element={<DeckEditor />} />
          <Route path="/collection/decks/:id" element={<DeckEditor />} />
          <Route path="/trades" element={<Trades />} />
          <Route path="/trades/new" element={<NewProposal />} />
          <Route path="/trades/:id" element={<ConfirmTrade />} />
          <Route path="/friends" element={<Friends />} />
          <Route path="/requests" element={<Requests />} />
          <Route path="/requests/:id/deck" element={<AcceptChallenge />} />
          <Route path="/shop" element={<Shop />} />
          <Route path="/profile" element={<Profile />} />
          <Route path="/profile/avatar" element={<EditAvatar />} />
          <Route path="/profile/data" element={<AccountData />} />
          <Route path="/profile/password" element={<ChangePassword />} />
          <Route path="/profile/language" element={<Language />} />
          <Route path="/missions" element={<EchoTrials />} />
          <Route path="/history" element={<MatchHistory />} />
          <Route path="/logins" element={<DailyLogins />} />
          <Route path="/welcome" element={<FirstLogin />} />
          {/* "*" = any other address */}
          <Route path="*" element={<ComingSoonPage />} />
        </Routes>
      </AppGuard>
    </UserProvider>
  )
}
