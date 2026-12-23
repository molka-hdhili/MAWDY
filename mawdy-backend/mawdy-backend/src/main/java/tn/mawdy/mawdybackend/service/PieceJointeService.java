
package tn.mawdy.mawdybackend.service;

import tn.mawdy.mawdybackend.entity.PieceJointe;
import tn.mawdy.mawdybackend.repository.PieceJointeRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class PieceJointeService {

    private final PieceJointeRepository pieceJointeRepository;

    @Value("${mawdy.upload.dir:./mawdy-uploads}")
    private String uploadDirectory;

    private static final long MAX_FILE_SIZE = 15L * 1024 * 1024;
    private static final long MAX_IMAGE_PIXELS = 40_000_000L;

    // Départements autorisés à ajouter un PDF métier.
    private static final Long DEPT_SERVICES_GENERAUX = 2L;
    private static final Long DEPT_RECEPTION = 15L;

    public PieceJointeService(
            PieceJointeRepository pieceJointeRepository) {
        this.pieceJointeRepository = pieceJointeRepository;
    }

    // ==========================================
    // ENREGISTREMENT FICHIER
    // ==========================================

    public PieceJointe enregistrerFichier(
            MultipartFile fichier,
            Long documentId,
            Long utilisateurId,
            Long departementId,
            boolean signature) throws IOException {

        // 1. Vérification des paramètres.

        if (fichier == null || fichier.isEmpty()) {
            throw new IllegalArgumentException(
                    "Veuillez sélectionner un fichier.");
        }

        if (documentId == null || utilisateurId == null) {
            throw new IllegalArgumentException(
                    "Le document et l'utilisateur sont obligatoires.");
        }

        if (departementId == null) {
            throw new IllegalArgumentException(
                    "Le département est obligatoire.");
        }

        // 2. Autorisation des pièces jointes métier.
        // Les PDF sont autorisés pour Réception et Services généraux.
        // Les signatures suivent une règle séparée dans le Controller.

        if (!signature
                && !DEPT_SERVICES_GENERAUX.equals(departementId)
                && !DEPT_RECEPTION.equals(departementId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Les pièces jointes métier sont réservées à Réception et aux Services généraux."
            );
        }

        // 3. Vérification de la taille déclarée.

        if (fichier.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "Le fichier ne doit pas dépasser 15 Mo.");
        }

        // 4. Vérification du nom original.

        String nomOriginal = fichier.getOriginalFilename();

        if (nomOriginal == null || nomOriginal.isBlank()) {
            throw new IllegalArgumentException(
                    "Nom de fichier invalide.");
        }

        // Empêche l'utilisation d'un chemin fourni par le client.
        nomOriginal = Paths.get(nomOriginal)
                .getFileName()
                .toString();

        if (nomOriginal.isBlank()) {
            throw new IllegalArgumentException(
                    "Nom de fichier invalide.");
        }

        String extension = signature ? ".jpg" : ".pdf";

        boolean extensionValide = signature
                ? nomOriginal.toLowerCase().matches("^.+\\.(jpe?g)$")
                : nomOriginal.toLowerCase().endsWith(extension);

        if (!extensionValide) {
            throw new IllegalArgumentException(
                    signature
                            ? "La signature doit être un fichier JPEG (.jpg ou .jpeg)."
                            : "Le fichier doit avoir l'extension " + extension);
        }

        // 5. Lire et vérifier le contenu réel.

        byte[] contenu = fichier.getBytes();

        if (contenu.length == 0) {
            throw new IllegalArgumentException(
                    "Le fichier est vide.");
        }

        if (contenu.length > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "Le fichier ne doit pas dépasser 15 Mo.");
        }

        verifierContenu(contenu, signature);

        // 6. Calculer le hash SHA-256.

        String hash = calculerSha256(contenu);

        // 7. Préparer le répertoire de stockage.

        Path dossier = Paths.get(uploadDirectory)
                .toAbsolutePath()
                .normalize();

        Files.createDirectories(dossier);

        // 8. Générer un nom de stockage sécurisé.

        String nomStockage = UUID.randomUUID() + extension;

        Path chemin = dossier.resolve(nomStockage)
                .normalize();

        if (!dossier.equals(chemin.getParent())) {
            throw new IOException(
                    "Chemin de stockage invalide.");
        }

        // 9. Enregistrer le fichier sans écraser un fichier existant.

        Files.write(
                chemin,
                contenu,
                StandardOpenOption.CREATE_NEW,
                StandardOpenOption.WRITE
        );

        try {

            // 10. Créer l'entité PieceJointe.

            PieceJointe piece = new PieceJointe();

            piece.setDocumentId(documentId);
            piece.setNomFichier(nomOriginal);
            piece.setCheminFichier(chemin.toString());

            piece.setTypeMime(
                    signature
                            ? "image/jpeg"
                            : "application/pdf");

            piece.setTailleOctets((long) contenu.length);
            piece.setHashSha256(hash);
            piece.setAjoutePar(utilisateurId);
            piece.setDateAjout(LocalDateTime.now());

            // Séparation stricte entre document et signature.

            piece.setTypePiece(
                    signature
                            ? "SIGNATURE"
                            : "A_CLASSER");

            piece.setDepartementId(departementId);

            return pieceJointeRepository.save(piece);

        } catch (RuntimeException e) {

            // Si l'enregistrement en base échoue,
            // supprimer le fichier physique.

            Files.deleteIfExists(chemin);

            throw e;
        }
    }

    // ==========================================
    // VERIFICATION DU CONTENU
    // ==========================================

    private void verifierContenu(
            byte[] contenu,
            boolean signature) throws IOException {

        if (signature) {

            // Vérification de la signature binaire JPEG.

            if (contenu.length < 3
                    || (contenu[0] & 0xFF) != 0xFF
                    || (contenu[1] & 0xFF) != 0xD8
                    || (contenu[2] & 0xFF) != 0xFF) {

                throw new IllegalArgumentException(
                        "Le fichier n'est pas une image JPEG valide.");
            }

            // Décodage réel de l'image.

            BufferedImage image;

            try (ByteArrayInputStream input =
                         new ByteArrayInputStream(contenu)) {

                image = ImageIO.read(input);
            }

            if (image == null) {
                throw new IllegalArgumentException(
                        "Impossible de décoder l'image de signature.");
            }

            try {
                long nombrePixels =
                        (long) image.getWidth() * image.getHeight();

                if (nombrePixels <= 0
                        || nombrePixels > MAX_IMAGE_PIXELS) {

                    throw new IllegalArgumentException(
                            "Les dimensions de l'image de signature sont invalides.");
                }

            } finally {
                image.flush();
            }

        } else {

            // Vérification de l'en-tête PDF.

            if (contenu.length < 5
                    || contenu[0] != '%'
                    || contenu[1] != 'P'
                    || contenu[2] != 'D'
                    || contenu[3] != 'F'
                    || contenu[4] != '-') {

                throw new IllegalArgumentException(
                        "Le fichier n'est pas un PDF valide.");
            }
        }
    }

    // ==========================================
    // CALCUL SHA-256
    // ==========================================

    private String calculerSha256(byte[] contenu) {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            return HexFormat.of()
                    .formatHex(digest.digest(contenu));

        } catch (NoSuchAlgorithmException e) {

            throw new IllegalStateException(
                    "SHA-256 n'est pas disponible.",
                    e);
        }
    }
}
