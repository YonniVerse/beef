import { Head, router } from '@inertiajs/react';
import { useEffect, useRef, useState } from 'react';
import { Button } from '../components/ui/Button';

type GoogleApi = {
    accounts: {
        id: {
            initialize: (options: { client_id: string; callback: (response: { credential: string }) => void }) => void;
            renderButton: (element: HTMLElement, options: Record<string, string>) => void;
        };
    };
};

declare global {
    interface Window {
        google?: GoogleApi;
    }
}

const googleScriptSource = 'https://accounts.google.com/gsi/client';

export default function AdminLogin({ googleClientId }: { googleClientId?: string }) {
    const target = useRef<HTMLDivElement>(null);
    const [error, setError] = useState('');

    useEffect(() => {
        if (!googleClientId) {
            return;
        }

        const renderGoogleButton = () => {
            if (!window.google || !target.current) {
                return;
            }

            window.google.accounts.id.initialize({
                client_id: googleClientId,
                callback: (response) =>
                    router.post(
                        '/admin/login',
                        { idToken: response.credential },
                        {
                            onError: (errors) => setError(errors.idToken ?? Object.values(errors)[0] ?? ''),
                        },
                    ),
            });
            window.google.accounts.id.renderButton(target.current, {
                theme: 'outline',
                size: 'large',
                text: 'signin_with',
                width: '320',
            });
        };

        if (window.google) {
            renderGoogleButton();
            return;
        }

        const existingScript = document.querySelector<HTMLScriptElement>(`script[src="${googleScriptSource}"]`);
        const script = existingScript ?? document.createElement('script');
        script.src = googleScriptSource;
        script.async = true;
        script.addEventListener('load', renderGoogleButton);

        if (!existingScript) {
            script.dataset.googleIdentityServices = 'true';
            document.head.appendChild(script);
        }

        return () => script.removeEventListener('load', renderGoogleButton);
    }, [googleClientId]);

    return (
        <>
            <Head title="Connexion admin | Beef" />
            <main className="grid min-h-screen place-items-center bg-stone-50 p-4">
                <section className="w-full max-w-sm rounded-xl bg-white p-6 shadow-sm">
                    <p className="text-sm font-semibold uppercase tracking-wide text-red-700">Beef</p>
                    <h1 className="mt-2 text-2xl font-bold">Espace admin</h1>
                    <p className="mt-2 text-stone-700">Utilisez une adresse autorisée.</p>
                    <div ref={target} className="mt-6" />
                    {!googleClientId && (
                        <Button type="button" disabled>
                            Google n’est pas configuré
                        </Button>
                    )}
                    {error && (
                        <p className="mt-3 text-sm text-red-800" role="alert">
                            {error}
                        </p>
                    )}
                </section>
            </main>
        </>
    );
}
