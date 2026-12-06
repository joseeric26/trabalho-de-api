package com.trabalho.controller;

import com.trabalho.dto.PaginaUsuariosDto;
import com.trabalho.dto.UsuarioDto;
import com.trabalho.erro.EmailJaCadastradoException;
import com.trabalho.repository.UsuarioRepository;
import com.trabalho.usuarios.UsuarioEntradaValidator;
import java.nio.charset.StandardCharsets;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import com.trabalho.model.Usuario;
import org.springframework.security.oauth2.jwt.Jwt;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import com.trabalho.service.JwtService;
import java.util.Map;
import org.springframework.web.bind.annotation.*;
import org.postgresql.util.PSQLException;
import org.springframework.dao.DataAccessException;

@RestController
public class UsuarioController {

    private final UsuarioRepository usuarioRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    // O Spring fornece o repositório e o BCrypt configurado em SenhaConfig.
    public UsuarioController(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService; // Guarda o serviço que o Spring fornece ao controller.
    }

    // Registra o validador de nome e e-mail para as rotas que recebem UsuarioDto.
    @InitBinder("usuarioDto")
    public void configurarValidacao(WebDataBinder binder) {
        binder.addValidators(UsuarioEntradaValidator.VALIDADOR);
    }

    @PostMapping("/usuarios")
    public ResponseEntity<UsuarioDto> receber(@RequestBody @Validated UsuarioDto entrada) {
        // @RequestBody lê o JSON e @Validated aplica as regras de nome e e-mail.

        // Linha usada no teste temporário do erro 500:
        // throw new IllegalStateException("Falha simulada para testar o erro 500.");

        int linhasInseridas = usuarioRepository.inserirUsuario(
                entrada.getNome(), entrada.getEmail());

        if (linhasInseridas == 0) {
            throw new EmailJaCadastradoException();
        }

        return ResponseEntity.status(201).body(entrada);
    }

    @PostMapping("/register")
    public ResponseEntity<UsuarioDto> registrar(@RequestBody @Validated UsuarioDto entrada) {
        String senha = entrada.getSenha();

        // Exige pelo menos 8 caracteres e respeita o limite de 72 bytes do BCrypt.
        if (senha == null || senha.isBlank()
                || senha.codePointCount(0, senha.length()) < 8
                || senha.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A senha deve ter pelo menos 8 caracteres e até 72 bytes.");
        }

        // O banco recebe o hash e atribui o perfil padrão cliente.
        String senhaHash = passwordEncoder.encode(senha);
        int linhasInseridas = usuarioRepository.registrarUsuario(
                entrada.getNome(), entrada.getEmail(), senhaHash);

        if (linhasInseridas == 0) {
            throw new EmailJaCadastradoException();
        }

        // Monta a resposta do cadastro com os dados públicos.
        UsuarioDto resposta = new UsuarioDto();
        resposta.setNome(entrada.getNome());
        resposta.setEmail(entrada.getEmail());
        return ResponseEntity.status(201).body(resposta);
    }

    // Exige o token no Swagger e recebe os novos dados do cadastro.
    @SecurityRequirement(name = "bearerAuth")
    @PutMapping("/usuarios/{id}")
    public ResponseEntity<Void> atualizarUsuario(
            @PathVariable("id") Long id,
            @RequestBody @Validated UsuarioDto entrada) {

        // Busca pelo ID da URL. Se o usuário não existir, retorna 404.
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Usuário não encontrado."));

        // Altera somente o nome e o e-mail do usuário encontrado.
        usuario.atualizarCadastro(entrada.getNome(), entrada.getEmail());

        try {
            usuarioRepository.saveAndFlush(usuario);
        } catch (DataAccessException erro) {
            // O Spring envolve o erro do banco. Percorremos as causas até achar a do PostgreSQL.
            for (Throwable causa = erro; causa != null; causa = causa.getCause()) {
                if (causa instanceof PSQLException erroPostgres) {
                    var detalhe = erroPostgres.getServerErrorMessage();

                    // 23505 indica duplicidade. O nome da restrição identifica o campo e-mail.
                    if ("23505".equals(erroPostgres.getSQLState())
                            && detalhe != null
                            && "uk_usuarios_email".equals(detalhe.getConstraint())) {
                        throw new EmailJaCadastradoException();
                    }
                }
            }

            // Preserva o tratamento original para outros erros do banco.
            throw erro;
        }

        // Retorna 204 com o corpo vazio.
        return ResponseEntity.noContent().build();
    }

    // Exclui o usuário indicado na URL após a autorização do administrador.
    @SecurityRequirement(name = "bearerAuth")
    @DeleteMapping("/usuarios/{id}")
    public ResponseEntity<Void> excluirUsuario(@PathVariable("id") Long id) {
        // Busca o cadastro. Se o ID não existir, devolve HTTP 404.
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Usuário não encontrado."));

        // Exclui do PostgreSQL o cadastro encontrado.
        usuarioRepository.delete(usuario);

        // Confirma a exclusão com HTTP 204 e corpo vazio.
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/usuarios")
    public PaginaUsuariosDto listar(
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "limit", defaultValue = "10") int limit,
            @RequestParam(name = "sort", defaultValue = "id") String sort,
            @RequestParam(name = "order", defaultValue = "asc") String order,
            @RequestParam(name = "nome", defaultValue = "") String nome,
            @RequestParam(name = "email", defaultValue = "") String email,
            @RequestParam(name = "minId", required = false) Long minId,
            @RequestParam(name = "maxId", required = false) Long maxId
    ) {
        if (page < 1 || limit < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "page e limit devem ser maiores que zero.");
        }
        int limite = Math.min(limit, 100);

        // Aceita apenas os campos e direções previstos na rota.
        if (!sort.equals("id") && !sort.equals("nome") && !sort.equals("email")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "sort deve ser id, nome ou email.");
        }
        if (!order.equalsIgnoreCase("asc") && !order.equalsIgnoreCase("desc")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "order deve ser asc ou desc.");
        }

        Sort ordenacao = Sort.by(Sort.Direction.fromString(order), sort);
        if (!sort.equals("id")) {
            // O ID desempata registros com o mesmo valor de ordenação.
            ordenacao = ordenacao.and(Sort.by("id").ascending());
        }

        // A primeira página da URL é 1, e a do Spring Data é 0.
        var paginacao = PageRequest.of(page - 1, limite, ordenacao);
        if (paginacao.getOffset() > Integer.MAX_VALUE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Página fora do intervalo.");
        }

        long inicio = minId == null ? Long.MIN_VALUE : minId;
        long fim = maxId == null ? Long.MAX_VALUE : maxId;
        if (inicio > fim) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "minId deve ser menor ou igual a maxId.");
        }

        // O banco aplica os filtros antes de selecionar a página.
        var pagina = usuarioRepository
                .findByNomeContainingIgnoreCaseAndEmailContainingIgnoreCaseAndIdBetween(
                        nome, email, inicio, fim, paginacao);

        var dados = pagina.map(usuario -> {
            UsuarioDto dto = new UsuarioDto();
            dto.setId(usuario.getId());
            dto.setNome(usuario.getNome());
            dto.setEmail(usuario.getEmail());
            return dto;
        }).getContent();

        int totalPaginas = pagina.getTotalPages();
        var meta = new PaginaUsuariosDto.Meta(
                pagina.getTotalElements(), limite, page, totalPaginas);

        // Preenche os links disponíveis antes de devolver a resposta.
        if (totalPaginas > 0) {
            meta.setFirst(linkPagina(1, limite));
            meta.setLast(linkPagina(totalPaginas, limite));

            if (page < totalPaginas) {
                meta.setNext(linkPagina(page + 1, limite));
            }
            if (page > 1) {
                meta.setPrev(linkPagina(Math.min(page - 1, totalPaginas), limite));
            }
        }

        return new PaginaUsuariosDto(dados, meta);
    }

    private String linkPagina(int numeroPagina, int limite) {
        // Preserva os filtros e a ordenação da URL atual.
        return ServletUriComponentsBuilder.fromCurrentRequest()
                .replaceQueryParam("page", numeroPagina)
                .replaceQueryParam("limit", limite)
                .build(true)
                .toUriString();
    }
    private Usuario verificarCredenciais(String email, String senha) {
        // Usa a mesma resposta para todas as falhas de login.
        var erro = new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos."
        );

        // O BCrypt usado no cadastro aceita senhas de até 72 bytes.
        if (email == null || email.isBlank() || senha == null || senha.isBlank()
                || senha.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw erro;
        }

        // Procura o usuário no banco. Se o e-mail não existir, encerra com 401.
        Usuario usuario = usuarioRepository.findByEmail(email).orElseThrow(() -> erro);

        // Cadastros antigos podem estar sem hash. Para os demais, confere a senha.
        String hashSalvo = usuario.getSenhaHash();
        if (hashSalvo == null || !passwordEncoder.matches(senha, hashSalvo)) {
            throw erro;
        }

        // O login usará o ID e o perfil deste usuário para gerar o token.
        return usuario;
    }

    // Atende o GET /perfil e recebe o JWT guardado pelo interceptor.
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/perfil")
    public ResponseEntity<Map<String, Object>> perfil(@RequestAttribute("jwt") Jwt jwt) {
        // No login, o ID foi gravado como texto em "sub". Aqui ele volta a ser um número.
        Long id = Long.valueOf(jwt.getSubject());

        // Lê o perfil que a API colocou no token ao autenticar o usuário.
        String perfil = jwt.getClaimAsString("perfil");

        // Responde com HTTP 200 e os campos "id" e "perfil" em JSON.
        return ResponseEntity.ok(Map.of("id", id, "perfil", perfil));
    }

    // Recebe o e-mail e a senha enviados no corpo JSON do login.
    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody UsuarioDto entrada) {
        // Se as credenciais forem inválidas, este método interrompe o login com 401.
        Usuario usuario = verificarCredenciais(entrada.getEmail(), entrada.getSenha());

        // Gera o JWT com o ID e o perfil do usuário encontrado no banco.
        String token = jwtService.gerarToken(usuario);

        // Responde com 200 OK e um JSON com os campos "token" e "tipo".
        return ResponseEntity.ok(Map.of("token", token, "tipo", "Bearer"));
    }
}