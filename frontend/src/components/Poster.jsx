import { useState } from 'react';
import { assetUrl } from '../api/httpClient';

// Full class names (not built dynamically) so Tailwind can detect them.
const gradients = [
    'from-indigo-500 to-purple-800',
    'from-rose-500 to-orange-600',
    'from-emerald-500 to-teal-800',
    'from-sky-500 to-blue-800',
];

export default function Poster({ url, title, seed = 0, className = '' }) {
    // Remember WHICH url failed (not just "failed"), so a new upload gets a fresh chance. Derived, no effect needed.
    const [failedSrc, setFailedSrc] = useState(null);
    const src = assetUrl(url);

    if (!src || failedSrc === src) {
        return (
            <div role="img" aria-label={`${title} (no poster)`}
                 className={`flex items-center justify-center bg-linear-to-br p-3 text-center text-sm font-bold ${gradients[seed % gradients.length]} ${className}`}>
                <span className="line-clamp-4 drop-shadow">{title}</span>
            </div>
        );
    }

    return (
        <img src={src} alt={`${title} poster`} loading="lazy" decoding="async"
             onError={() => setFailedSrc(src)}
             className={`object-cover ${className}`} />
    );
}