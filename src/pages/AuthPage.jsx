
import { useState } from 'react';
import {
  ArrowLeft,
  Bike,
  Eye,
  EyeOff,
  LockKeyhole,
  Mail,
  ShieldCheck,
  UserRound
} from 'lucide-react';

import { authService } from '../services/api/authService.js';

export default function AuthPage({
  mode,
  onBack,
  bookingIntent = false,
  onDemoAuthenticated
}) {
  const isSignUp = mode === 'sign-up';

  const [showPassword, setShowPassword] = useState(false);
  const [message, setMessage] = useState('');
  const [formError, setFormError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();

    if (submitting) return;

    setFormError('');
    setMessage('');
    setSubmitting(true);

    const formData = new FormData(event.currentTarget);

    try {
      const email = String(formData.get('email') ?? '').trim();
      const password = String(formData.get('password') ?? '');

      let response;

      if (isSignUp) {
        const name = String(formData.get('name') ?? '').trim();
        const phone = String(formData.get('phone') ?? '').trim();

        if (password !== formData.get('confirmPassword')) {
          throw new Error('Your passwords do not match. Please try again.');
        }

        if (password.length < 10) {
          throw new Error('Password must contain at least 10 characters.');
        }

        response = await authService.register(
          {
            fullName: name,
            email,
            phoneNumber: phone
          },
          password
        );
      } else {
        response = await authService.signIn(email, password);
      }

      const customer = response.customer;

      if (bookingIntent && onDemoAuthenticated) {
        onDemoAuthenticated({
          name: customer?.fullName || '',
          email: customer?.email || email,
          phone: customer?.phoneNumber || ''
        });

        return;
      }

      setMessage(
        isSignUp
          ? 'Your RideNow account has been created successfully!'
          : `Welcome back${customer?.fullName ? `, ${customer.fullName}` : ''}! You are signed in.`
      );
    } catch (error) {
      setFormError(
        error instanceof Error
          ? error.message
          : 'Authentication failed. Please try again.'
      );
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <section className="auth-page">
      <div className="auth-shell">
        <button
          className="page-back-arrow auth-back-arrow"
          type="button"
          onClick={onBack}
          aria-label="Go back"
        >
          <ArrowLeft size={18} />
        </button>

        <aside className="auth-promo">
          <a className="brand auth-brand" href="#home" aria-label="RideNow home">
            <Bike size={29} strokeWidth={2.5} />
            <span>
              Ride<span className="brand-accent">Now</span>
            </span>
          </a>

          <div className="auth-promo-copy">
            <span className="auth-promo-icon">
              <ShieldCheck size={23} />
            </span>

            <p className="auth-eyebrow">YOUR NEXT RIDE STARTS HERE</p>

            <h1>
              {isSignUp
                ? 'Make room for more adventures.'
                : 'Good to see you again.'}
            </h1>

            <p>
              Explore bikes and scooters for the ride you have in mind.
              Your RideNow account gives you access to your bookings.
            </p>
          </div>

          <p className="auth-promo-footnote">
            Secure account access powered by RideNow
          </p>
        </aside>

        <div className="auth-form-side">
          <div className="auth-form-wrap">
            <p className="auth-eyebrow">
              {isSignUp ? 'JOIN RIDENOW' : 'WELCOME BACK'}
            </p>

            <h2>
              {isSignUp ? 'Create your account' : 'Sign in to RideNow'}
            </h2>

            <p className="auth-form-intro">
              {bookingIntent
                ? 'Sign in or create an account to continue with your selected vehicle.'
                : isSignUp
                  ? 'A few details to get your rider profile started.'
                  : 'Enter your email and password to continue.'}
            </p>

            <form className="auth-form" onSubmit={handleSubmit}>
              {isSignUp && (
                <>
                  <label htmlFor="full-name">Full name</label>

                  <div className="auth-input-wrap">
                    <UserRound size={17} />
                    <input
                      id="full-name"
                      name="name"
                      type="text"
                      autoComplete="name"
                      placeholder="Enter your full name"
                      minLength={2}
                      maxLength={120}
                      required
                      disabled={submitting}
                    />
                  </div>

                  <label htmlFor="phone">Mobile number</label>

                  <div className="auth-input-wrap">
                    <span className="phone-prefix">+91</span>
                    <input
                      id="phone"
                      name="phone"
                      type="tel"
                      autoComplete="tel-national"
                      placeholder="10-digit mobile number"
                      pattern="[0-9]{10}"
                      title="Enter a 10-digit mobile number"
                      required
                      disabled={submitting}
                    />
                  </div>
                </>
              )}

              <label htmlFor="email">Email address</label>

              <div className="auth-input-wrap">
                <Mail size={17} />
                <input
                  id="email"
                  name="email"
                  type="email"
                  autoComplete="email"
                  placeholder="you@example.com"
                  required
                  disabled={submitting}
                />
              </div>

              <label htmlFor="password">Password</label>

              <div className="auth-input-wrap">
                <LockKeyhole size={17} />
                <input
                  id="password"
                  name="password"
                  type={showPassword ? 'text' : 'password'}
                  autoComplete={isSignUp ? 'new-password' : 'current-password'}
                  placeholder={
                    isSignUp ? 'At least 10 characters' : 'Enter your password'
                  }
                  minLength={isSignUp ? 10 : undefined}
                  maxLength={72}
                  required
                  disabled={submitting}
                />

                <button
                  className="password-visibility"
                  type="button"
                  onClick={() => setShowPassword(value => !value)}
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                  disabled={submitting}
                >
                  {showPassword ? <EyeOff size={17} /> : <Eye size={17} />}
                </button>
              </div>

              {isSignUp && (
                <>
                  <label htmlFor="confirm-password">Confirm password</label>

                  <div className="auth-input-wrap">
                    <LockKeyhole size={17} />
                    <input
                      id="confirm-password"
                      name="confirmPassword"
                      type={showPassword ? 'text' : 'password'}
                      autoComplete="new-password"
                      placeholder="Re-enter your password"
                      minLength={10}
                      maxLength={72}
                      required
                      disabled={submitting}
                    />
                  </div>

                  <label className="auth-checkbox">
                    <input type="checkbox" name="terms" required disabled={submitting} />
                    <span>
                      I agree to the rental terms and privacy policy when they
                      are published.
                    </span>
                  </label>
                </>
              )}

              {!isSignUp && (
                <div className="auth-form-options">
                  <button
                    className="auth-muted-link"
                    type="button"
                    onClick={() =>
                      setMessage('Please contact RideNow support for password assistance.')
                    }
                    disabled={submitting}
                  >
                    Forgot password?
                  </button>
                </div>
              )}

              {formError && (
                <p className="auth-form-error" role="alert">
                  {formError}
                </p>
              )}

              {message && (
                <p className="auth-form-message" role="status">
                  {message}
                </p>
              )}

              <button
                className="button button-primary auth-submit"
                type="submit"
                disabled={submitting}
              >
                {submitting
                  ? 'Please wait...'
                  : isSignUp
                    ? 'Create account'
                    : 'Sign in'}
              </button>
            </form>

            <p className="auth-switch">
              {isSignUp ? 'Already have an account?' : 'New to RideNow?'}{' '}
              <a href={isSignUp ? '#/sign-in' : '#/sign-up'}>
                {isSignUp ? 'Sign in' : 'Create an account'}
              </a>
            </p>

            <p className="auth-demo-note">
              Your account details are submitted securely to the RideNow backend.
            </p>
          </div>
        </div>
      </div>
    </section>
  );
}
