ALTER TABLE usuarios
    -- Guarda o hash que a API vai gerar no registro.
    -- Os cadastros anteriores podem continuar sem credencial de login.
    ADD COLUMN IF NOT EXISTS senha_hash TEXT,

    -- Usuários existentes e novos recebem o perfil clientes por padrão.
    -- O CHECK limita os valores aceitos pelo banco.
    -- Usa cliente como padrão e aceita somente os três perfis do projeto.
    ADD COLUMN IF NOT EXISTS perfil TEXT NOT NULL DEFAULT 'cliente'
        CHECK (perfil IN ('cliente', 'admin', 'tecnico'));