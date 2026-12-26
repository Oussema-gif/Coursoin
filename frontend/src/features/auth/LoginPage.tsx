import { useState } from "react";
import { ArrowRight, LoaderCircle } from "lucide-react";

import { useForm } from "react-hook-form";
import { useNavigate } from "react-router-dom";
import { login } from "./api";

type LoginFormValues = {
  usernameOrEmail: string;
  password: string;
};

export function LoginPage() {
  const [serverError, setServerError] = useState<string | null>(null);
  const [isLoggingIn, setIsLoggingIn] = useState(false);
  const navigate = useNavigate();
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<LoginFormValues>({
    defaultValues: { usernameOrEmail: "", password: "" },
  });

  async function onSubmit(values: LoginFormValues) {
    setServerError(null);
    setIsLoggingIn(true);
    try {
      await login(values.usernameOrEmail, values.password);
      navigate("/", { replace: true });
    } catch {
      setIsLoggingIn(false);
      setServerError("Unable to sign in. Check your credentials and try again.");
    }
  }

  return (
    <main className="sign-in">
      <section>
        <div className="wordmark"><img src="/favicon.svg" width="44" alt="" /> Coursoin</div>
        <h1>Sign in</h1>
        <p>Use your hospital account to open your workspace.</p>
          <form onSubmit={handleSubmit(onSubmit)} className="auth-form">
            <div className="auth-field">
              <label htmlFor="usernameOrEmail">Username or email</label>
              <input
                id="usernameOrEmail"
                autoComplete="username"
                placeholder="you@example.com"
                {...register("usernameOrEmail", {
                  required: "Username or email is required",
                })}
              />
              {errors.usernameOrEmail && (
                <span role="alert" className="auth-field-error">
                  {errors.usernameOrEmail.message}
                </span>
              )}
            </div>

            <div className="auth-field">
              <div className="auth-label-row">
                <label htmlFor="password">Password</label>

              </div>
              <input
                id="password"
                type="password"
                autoComplete="current-password"
                placeholder="Enter your password"
                {...register("password", {
                  required: "Password is required",
                })}
              />
              {errors.password && (
                <span role="alert" className="auth-field-error">{errors.password.message}</span>
              )}
            </div>

            {serverError && (
              <div className="auth-error" role="alert">
                <span className="auth-error-dot" />
                {serverError}
              </div>
            )}

            <button
              className="auth-submit"
              type="submit"
              disabled={isSubmitting || isLoggingIn}
            >
              <span>{isLoggingIn ? "Opening workspace" : "Sign in"}</span>
              {isLoggingIn ? (
                <LoaderCircle size={18} className="auth-spin" />
              ) : (
                <ArrowRight size={18} />
              )}
            </button>
          </form>
      </section>
    </main>
  );
}
