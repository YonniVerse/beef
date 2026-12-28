import { useEffect, useRef, useState, type KeyboardEvent, type PointerEvent } from 'react';
import type { CropPosition } from '../placePhoto';

const moves: Record<string, [number, number]> = {
    ArrowLeft: [-1, 0],
    ArrowRight: [1, 0],
    ArrowUp: [0, -1],
    ArrowDown: [0, 1],
};

type PhotoCropperProps = {
    file: File;
    position: CropPosition;
    onMove: (position: CropPosition) => void;
    onUnreadable: () => void;
};

export function PhotoCropper({ file, position, onMove, onUnreadable }: PhotoCropperProps) {
    const [url, setUrl] = useState<string | null>(null);
    const image = useRef<HTMLImageElement>(null);

    useEffect(() => {
        const objectUrl = URL.createObjectURL(file);
        setUrl(objectUrl);

        return () => URL.revokeObjectURL(objectUrl);
    }, [file]);

    const drag = (event: PointerEvent) => {
        if (!event.currentTarget.hasPointerCapture(event.pointerId) || !image.current) return;
        const { naturalWidth, naturalHeight, clientWidth, clientHeight } = image.current;
        const scale = Math.max(clientWidth / naturalWidth, clientHeight / naturalHeight);
        // La photo suit le doigt : la tirer vers la droite montre sa partie gauche.
        onMove({
            x: shift(position.x, -event.movementX, naturalWidth * scale - clientWidth),
            y: shift(position.y, -event.movementY, naturalHeight * scale - clientHeight),
        });
    };

    const pressKey = (event: KeyboardEvent) => {
        const move = moves[event.key];
        if (!move) return;
        event.preventDefault();
        const step = event.shiftKey ? 0.1 : 0.02;
        onMove({ x: clamp(position.x + move[0] * step), y: clamp(position.y + move[1] * step) });
    };

    if (!url) return null;

    return (
        <div className="grid gap-1">
            <div
                role="group"
                tabIndex={0}
                aria-label="Cadrage de la photo, à déplacer avec les flèches"
                className="cursor-grab touch-none rounded-lg focus-visible:outline-2 focus-visible:outline-red-700"
                onPointerDown={(event) => event.currentTarget.setPointerCapture(event.pointerId)}
                onPointerMove={drag}
                onKeyDown={pressKey}
            >
                <img
                    ref={image}
                    src={url}
                    alt="Aperçu du cadrage"
                    draggable={false}
                    onError={onUnreadable}
                    style={{ objectPosition: `${position.x * 100}% ${position.y * 100}%` }}
                    className="aspect-video w-full rounded-lg object-cover"
                />
            </div>
            <p className="text-sm text-stone-600">Fais glisser la photo pour choisir le cadrage.</p>
        </div>
    );
}

function shift(value: number, distance: number, hiddenPixels: number): number {
    return hiddenPixels < 1 ? value : clamp(value + distance / hiddenPixels);
}

function clamp(value: number): number {
    return Math.min(1, Math.max(0, value));
}
