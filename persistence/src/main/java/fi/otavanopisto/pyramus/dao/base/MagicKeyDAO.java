package fi.otavanopisto.pyramus.dao.base;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;

import fi.otavanopisto.pyramus.dao.PyramusEntityDAO;
import fi.otavanopisto.pyramus.domainmodel.base.MagicKey;
import fi.otavanopisto.pyramus.domainmodel.base.MagicKeyScope;
import fi.otavanopisto.pyramus.domainmodel.base.MagicKey_;

@Stateless
public class MagicKeyDAO extends PyramusEntityDAO<MagicKey> {

  public MagicKey create(MagicKeyScope scope) {
    EntityManager entityManager = getEntityManager();

    Date now = new Date(System.currentTimeMillis());
    String name = UUID.randomUUID().toString();

    MagicKey magicKey = new MagicKey();
    magicKey.setCreated(now);
    magicKey.setName(name);
    magicKey.setScope(scope);

    entityManager.persist(magicKey);

    return magicKey;
  }

  public MagicKey findByName(String name) {
    EntityManager entityManager = getEntityManager(); 
    
    CriteriaBuilder criteriaBuilder = entityManager.getCriteriaBuilder();
    CriteriaQuery<MagicKey> criteria = criteriaBuilder.createQuery(MagicKey.class);
    Root<MagicKey> root = criteria.from(MagicKey.class);
    criteria.select(root);
    criteria.where(
        criteriaBuilder.equal(root.get(MagicKey_.name), name)
    );
    
    return getSingleResult(entityManager.createQuery(criteria));
  }
  
  public MagicKey updateName(MagicKey magicKey, String name) {
    EntityManager entityManager = getEntityManager(); 
    
    magicKey.setName(name);
    
    entityManager.persist(magicKey);
    
    return magicKey;
  }
  
  public void deleteDeprecatedMagicKeys() {
    Date threshold = Date.from(Instant.now().minus(MagicKey.LIFETIME).minus(Duration.ofMinutes(1)));
    
    EntityManager entityManager = getEntityManager(); 
    
    CriteriaBuilder criteriaBuilder = entityManager.getCriteriaBuilder();
    CriteriaQuery<MagicKey> criteria = criteriaBuilder.createQuery(MagicKey.class);
    Root<MagicKey> root = criteria.from(MagicKey.class);
    criteria.select(root);
    criteria.where(
        criteriaBuilder.and(
          criteriaBuilder.lessThan(root.get(MagicKey_.created), threshold),
          criteriaBuilder.equal(root.get(MagicKey_.scope), MagicKeyScope.REQUEST)
        )
    );
    
    List<MagicKey> deprecatedMagicKeys = entityManager.createQuery(criteria).getResultList();
    
    for (MagicKey deprecatedMagicKey : deprecatedMagicKeys) {
      delete(deprecatedMagicKey);
    }
  }

  @Override
  public void delete(MagicKey magicKey) {
    super.delete(magicKey);
  }

}
