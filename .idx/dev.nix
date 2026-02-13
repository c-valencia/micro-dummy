# To learn more about how to use Nix to configure your environment
# see: https://developers.google.com/idx/guides/customize-idx-env
{ pkgs, ... }:
{
  # Which nixpkgs channel to use.
  channel = "stable-23.11";
  # Habilita el servicio de Docker en la VM de IDX
  services.docker.enable = true;
  # Use https://search.nixos.org/packages to find packages
  packages = [
    pkgs.jdk21      # <-- SIN COMA
    pkgs.maven      # <-- SIN COMA
    pkgs.docker     # <-- SIN COMA
    pkgs.awscli2    # <-- SIN COMA
  ];


  # Sets environment variables in the workspace
  env = {
    JAVA_HOME = "${pkgs.jdk21}";
    AZURE_ARTIFACTS_ENV = "local";
  };

  # Main IDX configuration
  idx = {
    extensions = [
      "vscjava.vscode-java-pack"
      "google.gemini-cli-vscode-ide-companion"
      "vmware.vscode-spring-boot-tool"
      "vscjava.vscode-maven"
      "ms-azuretools.vscode-docker"
    ];

    workspace = {
      # Runs when a workspace is first created
      onCreate = {
        installDeps = "mvn clean install -DskipTests"; # Saltamos tests para acelerar el inicio
        setupLocalstack = ''
          echo "Starting LocalStack container..."
          # Usamos --privileged para evitar errores de montado en la nube
          docker run --rm -d -p 4566:4566 --name localstack_main localstack/localstack
          
          echo "Waiting for LocalStack services..."
          sleep 15
          
          # Configuración inicial de parámetros
          aws --endpoint-url=http://localhost:4566 ssm put-parameter --name "mi.config.key" --value "valor-desde-localstack-al-inicio" --type String --overwrite --region us-east-1
        '';
      };

      onStart = {
        # Opcional: Asegurarse de que Docker esté vivo al reconectar
      };
    };

    previews = {
      enable = true;
      previews = [
        {
          command = ["mvn" "spring-boot:run" "-Dspring-boot.run.profiles=local"];
          manager = "web";
          id = "spring-boot-app";
          env = {
            SERVER_PORT = "$PORT";
          };
        }
      ];
    };
  };
}