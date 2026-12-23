
import { useEffect, useState } from 'react'
import { consulterPdf } from '../services/documentService'

export default function ApercuPdf({
                                      documentId,
                                      pieceJointeId,
                                      token,
                                  }) {
    const [pdfUrl, setPdfUrl] = useState('')
    const [erreur, setErreur] = useState('')
    const [chargement, setChargement] = useState(true)

    useEffect(() => {
        let url
        let annule = false

        async function chargerPdf() {
            setChargement(true)
            setErreur('')
            setPdfUrl('')

            try {
                const blob = await consulterPdf(
                    documentId,
                    pieceJointeId,
                    token,
                )

                if (annule) return

                if (blob.type && !blob.type.includes('pdf')) {
                    throw new Error(
                        'Le serveur ne retourne pas un fichier PDF. Vérifie la réponse de l’API.',
                    )
                }

                url = URL.createObjectURL(blob)
                setPdfUrl(url)
            } catch (error) {
                if (!annule) {
                    setErreur(
                        error.message || 'Impossible de charger le document PDF.',
                    )
                }
            } finally {
                if (!annule) setChargement(false)
            }
        }

        chargerPdf()

        return () => {
            annule = true
            if (url) URL.revokeObjectURL(url)
        }
    }, [documentId, pieceJointeId, token])

    if (chargement) {
        return (
            <div className="pdf-message">
                <span className="pdf-spinner" />
                <strong>Chargement du document...</strong>
                <span>Connexion au serveur MAWDY</span>
            </div>
        )
    }

    if (erreur) {
        return (
            <div className="pdf-message pdf-error">
                <strong>Impossible d’afficher le PDF</strong>
                <p>{erreur}</p>
                <small>
                    Vérifie les identifiants, l’authentification et que le backend
                    est démarré sur le port 8080.
                </small>
            </div>
        )
    }

    if (!pdfUrl) return null

    return (
        <div className="pdf-viewer">
            <div className="pdf-viewer-toolbar">
                <span>Document PDF</span>
                <a href={pdfUrl} target="_blank" rel="noreferrer">
                    Ouvrir dans un nouvel onglet
                </a>
            </div>

            <iframe
                className="pdf-iframe"
                src={pdfUrl}
                title="Aperçu du document PDF"
            />
        </div>
    )
}
