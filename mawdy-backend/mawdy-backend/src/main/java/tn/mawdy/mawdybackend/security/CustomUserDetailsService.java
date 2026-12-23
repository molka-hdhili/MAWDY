
package tn.mawdy.mawdybackend.security;

import tn.mawdy.mawdybackend.entity.Utilisateur;
import tn.mawdy.mawdybackend.entity.Role;
import tn.mawdy.mawdybackend.repository.UtilisateurRepository;
import tn.mawdy.mawdybackend.repository.RoleRepository;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UtilisateurRepository utilisateurRepository;
    private final RoleRepository roleRepository;

    public CustomUserDetailsService(
            UtilisateurRepository utilisateurRepository,
            RoleRepository roleRepository) {
        this.utilisateurRepository = utilisateurRepository;
        this.roleRepository = roleRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        Utilisateur utilisateur = utilisateurRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Utilisateur introuvable : " + email));

        if (utilisateur.getActif() == null
                || utilisateur.getActif() != 1) {
            throw new UsernameNotFoundException(
                    "Ce compte est désactivé.");
        }

        Role role = roleRepository.findById(utilisateur.getRoleId())
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Rôle introuvable pour cet utilisateur."));

        return User.withUsername(utilisateur.getEmail())
                .password(utilisateur.getMotDePasseHash())
                .authorities("ROLE_" + role.getNom())
                .build();
    }
}
